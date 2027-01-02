require "fileutils"
require "open3"
require "tmpdir"
require "yaml"

SCRIPT = File.expand_path("write-whats-new.rb", __dir__)
DOWNLOAD_ACTION = File.expand_path("../../.github/actions/download-release-notes/action.yml", __dir__)
CHANGELOG_ACTION = File.expand_path("../../.github/actions/generate-changelog/action.yml", __dir__)
WRITE_HIGHLIGHTS = YAML.load_file(CHANGELOG_ACTION).dig("runs", "steps").filter_map { |step| step["run"] }.join("\n")
  .lines.find { |line| line.include?("scripts/ci/write-whats-new.rb") }.sub("scripts/ci/write-whats-new.rb", SCRIPT)
CLIFF_CONFIG = File.expand_path("../../cliff.toml", __dir__)

def run(*command, input: "")
  output, status = Open3.capture2e(*command, stdin_data: input)
  [output, status.success?]
end

def git(*arguments, environment: {})
  output, passed = run(environment, "git", *arguments)
  raise "git #{arguments.first} failed: #{output}" unless passed
  output.strip
end

def commit(message, date: nil)
  git("commit", "--quiet", "--allow-empty", "--message", message, *(["--date", date] if date),
    environment: date ? { "GIT_COMMITTER_DATE" => date } : {})
end

def create_repository(version)
  git("init", "--quiet", "--initial-branch", "main")
  { "user.name" => "Test", "user.email" => "test@example.com", "commit.gpgsign" => "false",
    "core.hooksPath" => "/dev/null" }.each { |key, value| git("config", key, value) }
  File.write("cliff.toml", File.read(CLIFF_CONFIG))
  File.write("version.txt", "VERSION_NUMBER = #{version}\nBUILD_NUMBER = 1\n")
end

def written_lines(range)
  output, passed = run({ "range" => range }, "bash", "-o", "pipefail", "-c", WRITE_HIGHLIGHTS)
  raise "Could not write the highlights of #{range}: #{output}" unless passed
  [File.read("build/release-notes/whats-new.txt", encoding: "UTF-8"), output]
end

def expect_check(message, *problems)
  commit(message)
  output, passed = run("ruby", SCRIPT, "--check", "HEAD~1..HEAD")
  raise "The check gave the wrong result for #{message.inspect}: #{output}" unless passed == problems.empty?
  problems.each { |problem| raise "Missing #{problem.inspect} in: #{output}" unless output.include?(problem) }
end

def change_log(range)
  written_lines(range)
  File.read("build/release-notes/change-log.txt", encoding: "UTF-8")
end

Dir.mktmpdir do |directory|
  Dir.chdir(directory) do
    create_repository("1.3.0")

    commit("feat: Add the cast\n\nWhats-New: Meet the cast | Tap a person.", date: "2026-01-10T12:00:00+00:00")
    commit("fix(account): Keep the account\n\nWhats-New: Account switch | Switching no longer gets stuck.",
      date: "2026-01-11T12:00:00+00:00")
    git("tag", "v1.0.0")
    commit("chore: Tidy up", date: "2026-02-01T12:00:00+00:00")
    git("tag", "v1.1.0")
    commit("perf: Load faster\n\nWhats-New: Faster start | The app opens sooner.", date: "2026-03-01T12:00:00+00:00")
    git("tag", "v1.2.0-beta.1")
    commit("refactor: Move the search\n\nWhats-New: New search | Find the search at the top.\n" \
      "Whats-New: No separator here", date: "2026-03-02T23:30:00-05:00")
    git("tag", "v1.2.0")

    released = <<~LINES
      # 1.2.0 | 2026-03-03
      Improved | New search | Find the search at the top.
      Improved | Faster start | The app opens sooner.
      # 1.0.0 | 2026-01-11
      Fixed | Account switch | Switching no longer gets stuck.
      New | Meet the cast | Tap a person.
    LINES
    written = change_log("--current")
    raise "Wrong change log of a release build: #{written}" unless written == released

    commit("feat: Add a widget\n\nWhats-New: Home widget | Add | your next episode.", date: "2026-04-01T12:00:00+00:00")
    commit("fix: Refresh the widget\n\nWhats-New: Widget refresh | The widget updates again.",
      date: "2026-04-02T12:00:00+00:00")
    commit("feat: Nothing to say", date: "2026-04-05T12:00:00+00:00")
    commit("release: Prepare the build", date: "2026-04-06T12:00:00+00:00")

    unreleased = <<~LINES
      Fixed | Widget refresh | The widget updates again.
      New | Home widget | Add | your next episode.
    LINES
    written = change_log("--unreleased")
    raise "Write unreleased lines under the version of version.txt: #{written}" unless
      written == "# 1.3.0 | 2026-04-06\n#{unreleased}#{released}"
    lines, = written_lines("--unreleased")
    raise "Leave the lines of fix commits out of What's New: #{lines}" unless lines == "Home widget | Add | your next episode.\n"

    File.write("version.txt", "VERSION_NUMBER = 1.2.0\nBUILD_NUMBER = 1\n")
    written = change_log("--unreleased")
    raise "Write each version once: #{written}" unless
      written == "# 1.2.0 | 2026-04-06\n#{unreleased}#{released.sub("# 1.2.0 | 2026-03-03\n", "")}"
  end
end

Dir.mktmpdir do |directory|
  Dir.chdir(directory) do
    create_repository("1.0.0")
    line = "Whats-New: Faster start | The app opens sooner."
    released = "# 1.0.0 | 2026-03-02\nImproved | Faster start | The app opens sooner.\n"

    commit("perf: Load faster\n\n#{line}", date: "2026-03-01T12:00:00+00:00")
    commit("perf: Load even faster\n\n#{line}", date: "2026-03-02T12:00:00+00:00")
    written = change_log("--unreleased")
    raise "Write the line of two commits once, also with no tag: #{written}" unless written == released

    git("tag", "v1.0.0")
    written = change_log("--current")
    raise "Keep the release as it is with no commit after its tag: #{written}" unless written == released

    commit("release: v1.0.0", date: "2026-03-03T12:00:00+00:00")
    written = change_log("--unreleased")
    raise "Keep the release as it is with only a skipped commit after its tag: #{written}" unless written == released

    commit("feat: Nothing to say", date: "2026-03-04T12:00:00+00:00")
    written = change_log("--unreleased")
    raise "Keep the release as it is with no line after its tag: #{written}" unless written == released

    commit("perf: Load faster again\n\n#{line}", date: "2026-03-05T12:00:00+00:00")
    written = change_log("--unreleased")
    raise "Keep the release as it is with only a repeated line after its tag: #{written}" unless written == released
  end
end

Dir.mktmpdir do |directory|
  Dir.chdir(directory) do
    create_repository("0.3.0")

    commit("feat: Add the first screen")
    git("tag", "v0.1.0")
    lines, = written_lines("--current")
    raise "A build with no lines needs an empty file" unless lines.empty?

    commit("feat(cast): Add the person sheet\n\nWhats-New: Meet the cast | Tap a person to see their other shows.")
    commit("feat: Add dates\n\nWhats-New: Start dates | See the day that a show starts.")
    git("tag", "v0.2.0")
    commit("feat: Add a widget\n\nWhats-New: Home widget | Add your next episodes to the Home Screen.")
    previous_build = git("rev-parse", "HEAD")
    git("tag", "v0.3.0-beta.1")
    commit("feat: Add shortcuts\n\n- Add a menu\n\n" \
      "Whats-New: Episode shortcuts | Hold an \"episode\" for $5 | more.\n" \
      "Whats-New: Résumé 📅 | See when a show returns.\nEntire-Checkpoint: abc123")
    commit("feat: Repeat a line\n\nWhats-New: Meet the cast | Tap a person to see their other shows.")

    since_previous_build = <<~LINES
      Meet the cast | Tap a person to see their other shows.
      Episode shortcuts | Hold an "episode" for $5 | more.
      Résumé 📅 | See when a show returns.
    LINES
    unreleased = "#{since_previous_build}Home widget | Add your next episodes to the Home Screen.\n"
    lines, = written_lines("#{previous_build}..HEAD")
    raise "Wrong lines since the last weekly build: #{lines}" unless lines == since_previous_build
    lines, = written_lines("--unreleased")
    raise "Wrong unreleased lines: #{lines}" unless lines == unreleased
    lines, = written_lines("v0.1.0..HEAD")
    raise "Write equal lines once, and the older release last: #{lines}" unless
      lines == "#{unreleased}Start dates | See the day that a show starts.\n"

    git("tag", "v0.3.0")
    lines, = written_lines("--current")
    raise "Wrong lines for a release: #{lines}" unless lines == unreleased

    commit("feat: Add a badge\n\nWhats-New: No separator here")
    lines, output = written_lines("--unreleased")
    raise "Leave out a line in the wrong format: #{lines}" unless lines.empty?
    raise "Warn about a line in the wrong format: #{output}" unless output.include?("::warning::") && output.include?("No separator here")

    File.write("cliff.toml", File.read(CLIFF_CONFIG).sub(/^commit_preprocessors = \[.*?^\]\n/m, "").sub("[git]\n", <<~TOML))
      [git]
      commit_preprocessors = [{ pattern = "Whats-New: No separator here", replace = "Whats-New: New badge | See the badge on a show." }]
    TOML
    lines, output = written_lines("--unreleased")
    raise "A replace rule must correct a merged line: #{lines}" unless lines == "New badge | See the badge on a show.\n"
    raise "A corrected line needs no warning: #{output}" if output.include?("::warning::")
    File.write("cliff.toml", File.read(CLIFF_CONFIG))

    commit("feat: Add a badge\n\nWhats-New #Title | Tap it.")
    lines, output = written_lines("HEAD~1..HEAD")
    raise "Leave out a line without a colon: #{lines}" unless lines.empty? && output.include?("::warning::")

    commit("feat: Add a chart\n\nWhats-New: #1 this week | See which show tops the chart.")
    lines, = written_lines("HEAD~1..HEAD")
    raise "Keep a title that starts with a number sign: #{lines}" unless lines == "#1 this week | See which show tops the chart.\n"

    fifteen_words = "one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen"
    expect_check("feat: Add nothing to report")
    expect_check("feat: Add a line\n\nWhats-New: One two three four | #{fifteen_words}")
    expect_check("feat: Add a line\n\nWhats-New: Wrong format", "Title | Sentence")
    expect_check("feat: Add a line\n\nWhats-New: Title |", "Title | Sentence")
    expect_check("feat: Add a line\n\nWhats-New: One two three four five | Tap it.", "5 words")
    expect_check("feat: Add a line\n\nWhats-New: Title | #{fifteen_words} sixteen", "16 words")
    expect_check("feat: Add a line\n\nwhats-new: Title | Tap it.\n\n- More text below", "Title | Sentence")
    expect_check("feat: Add a line\n\nText above\nwhats-new: Title | Tap it.\nText below", "not at the end")
    expect_check("feat: Add a line\n\nWhats-New #Title | Tap it.", "Title | Sentence")
    expect_check("feat: Add a line\n\nWhats-New: #1 this week | See which show tops the chart.")
    expect_check("feat: Add a line\n\nWhats-New Top shows | Find popular shows.", "no colon")
    expect_check("feat: Add a line\n\nWhat's New: Title | Tap it.", "not at the end")
    expect_check("Add a line with no type\n\nWhats-New: Title | Tap it.", "not at the end")

    git("checkout", "--quiet", "-b", "feature")
    commit("feat: Add a part")
    git("checkout", "--quiet", "main")
    git("merge", "--quiet", "--no-ff", "feature", "--message", "feat: Finish it\n\nWhats-New: Wrong format")
    output, passed = run("ruby", SCRIPT, "--check", "HEAD~1..HEAD")
    raise "Check the message of a merge commit: #{output}" if passed || !output.include?("Title | Sentence")

    check_notes = YAML.load_file(DOWNLOAD_ACTION).dig("runs", "steps").find { |step| step["run"] }.fetch("run")
    downloaded = lambda do
      environment = { "GITHUB_WORKSPACE" => directory, "GITHUB_ENV" => File.join(directory, "environment") }
      system(environment, "bash", "-eo", "pipefail", "-c", check_notes)
    end
    FileUtils.mkdir_p("build/release-notes/play/en-US/changelogs")
    %w[CHANGELOG.md notes.txt play/en-US/changelogs/default.txt].each { |file| File.write("build/release-notes/#{file}", "- Notes") }
    highlight_files = %w[whats-new.txt change-log.txt].map { |name| "build/release-notes/#{name}" }
    highlight_files.each { |file| File.write(file, "") }
    raise "Accept a build with no highlights" unless downloaded.call
    highlight_files.each do |file|
      File.delete(file)
      raise "Refuse notes without #{file}" if downloaded.call
      File.write(file, "")
    end
  end
end
