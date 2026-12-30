require "open3"
require "tmpdir"

SCRIPT = File.expand_path("write-whats-new.rb", __dir__)
CLIFF_CONFIG = File.expand_path("../../cliff.toml", __dir__)

def run(*command, input: "")
  output, status = Open3.capture2e(*command, stdin_data: input)
  [output, status.success?]
end

def git(*arguments)
  output, passed = run("git", *arguments)
  raise "git #{arguments.first} failed: #{output}" unless passed
  output.strip
end

def commit(message)
  git("commit", "--quiet", "--allow-empty", "--message", message)
end

def written_lines(range)
  context, status = Open3.capture2("git", "cliff", range, "--context", err: File::NULL)
  raise "git cliff failed for #{range}" unless status.success?
  output, passed = run("ruby", SCRIPT, input: context)
  raise "Could not write the highlights: #{output}" unless passed
  [File.read("build/release-notes/whats-new.txt", encoding: "UTF-8"), output]
end

def expect_check(message, *problems)
  commit(message)
  output, passed = run("ruby", SCRIPT, "--check", "HEAD~1..HEAD")
  raise "The check gave the wrong result for #{message.inspect}: #{output}" unless passed == problems.empty?
  problems.each { |problem| raise "Missing #{problem.inspect} in: #{output}" unless output.include?(problem) }
end

Dir.mktmpdir do |directory|
  Dir.chdir(directory) do
    git("init", "--quiet", "--initial-branch", "main")
    { "user.name" => "Test", "user.email" => "test@example.com", "commit.gpgsign" => "false",
      "core.hooksPath" => "/dev/null" }.each { |key, value| git("config", key, value) }
    File.write("cliff.toml", File.read(CLIFF_CONFIG))

    commit("feat: Add the first screen")
    git("tag", "v0.1.0")
    lines, = written_lines("--current")
    raise "A build with no lines needs an empty file" unless lines.empty?

    commit("feat(cast): Add the person sheet\n\nWhats-New: Meet the cast | Tap a person to see their other shows.")
    commit("fix: Correct a date\n\n- Use the local time zone")
    git("tag", "v0.2.0")
    previous_build = git("rev-parse", "HEAD")
    commit("feat: Add shortcuts\n\n- Add a menu\n\n" \
      "Whats-New: Episode shortcuts | Hold an \"episode\" for $5 | more.\n" \
      "Whats-New: Résumé 📅 | See when a show returns.\nEntire-Checkpoint: abc123")
    commit("feat: Repeat a line\n\nWhats-New: Meet the cast | Tap a person to see their other shows.")

    unreleased = <<~LINES
      Meet the cast | Tap a person to see their other shows.
      Episode shortcuts | Hold an "episode" for $5 | more.
      Résumé 📅 | See when a show returns.
    LINES
    lines, = written_lines("--unreleased")
    raise "Wrong unreleased lines: #{lines}" unless lines == unreleased
    lines, = written_lines("#{previous_build}..HEAD")
    raise "Wrong lines since the last weekly build: #{lines}" unless lines == unreleased
    lines, = written_lines("v0.1.0..HEAD")
    raise "Write equal lines once, at the newest place: #{lines}" unless lines == unreleased

    git("tag", "v0.3.0")
    lines, = written_lines("--current")
    raise "Wrong lines for a release: #{lines}" unless lines == unreleased

    commit("feat: Add a badge\n\nWhats-New: No separator here")
    lines, output = written_lines("--unreleased")
    raise "Leave out a line in the wrong format: #{lines}" unless lines.empty?
    raise "Warn about a line in the wrong format: #{output}" unless output.include?("::warning::") && output.include?("No separator here")

    File.write("cliff.toml", File.read(CLIFF_CONFIG).sub("[git]\n", <<~TOML))
      [git]
      commit_preprocessors = [{ pattern = "Whats-New: No separator here", replace = "Whats-New: New badge | See the badge on a show." }]
    TOML
    lines, output = written_lines("--unreleased")
    raise "A replace rule must correct a merged line: #{lines}" unless lines == "New badge | See the badge on a show.\n"
    raise "A corrected line needs no warning: #{output}" if output.include?("::warning::")
    File.write("cliff.toml", File.read(CLIFF_CONFIG))

    fifteen_words = "one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen"
    expect_check("feat: Add nothing to report")
    expect_check("feat: Add a line\n\nWhats-New: One two three four | #{fifteen_words}")
    expect_check("feat: Add a line\n\nWhats-New: Wrong format", "Title | Sentence")
    expect_check("feat: Add a line\n\nWhats-New: Title |", "Title | Sentence")
    expect_check("feat: Add a line\n\nWhats-New: One two three four five | Tap it.", "5 words")
    expect_check("feat: Add a line\n\nWhats-New: Title | #{fifteen_words} sixteen", "16 words")
    expect_check("feat: Add a line\n\nwhats-new: Title | Tap it.\n\n- More text below", "Title | Sentence")
    expect_check("feat: Add a line\n\nText above\nwhats-new: Title | Tap it.\nText below", "not at the end")
    expect_check("Add a line with no type\n\nWhats-New: Title | Tap it.", "not at the end")
  end
end
