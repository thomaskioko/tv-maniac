require "tmpdir"
require "yaml"

Dir.mktmpdir do |directory|
  script = File.expand_path("write-release-notes.rb", __dir__)
  write_notes = lambda do |markdown|
    IO.popen(["ruby", script, "Beta abc123"], "w", chdir: directory) { |input| input.write(markdown) }
    raise "Could not prepare release notes" unless $?.success?
    %w[CHANGELOG.md notes.txt play/en-US/changelogs/default.txt].map do |file|
      File.read(File.join(directory, "build/release-notes", file), encoding: "UTF-8")
    end
  end

  heading = "## [Unreleased]\n\n"
  markdown = heading + "### Features\n\n- **ios**: Show dates\n- Add a widget\n"
  changelog, notes, play = write_notes.call(markdown)
  raise "The full changelog must retain Markdown" unless changelog == markdown
  raise "Missing plain text notes" unless notes == "- ios: Show dates\n- Add a widget" && play == notes

  markdown = heading + "- Show dates\n" + ("- Résumé 📅\n" * 600)
  changelog, notes, play = write_notes.call(markdown)
  raise "The download must keep all entries" unless changelog == markdown
  raise "Invalid tester notes" unless notes.valid_encoding? && notes.bytesize.between?(3900, 4000)
  raise "Invalid Play notes" unless play.valid_encoding? && play.size.between?(480, 500)
  raise "Play notes must come from the tester notes" unless notes.start_with?(play)

  _, notes, play = write_notes.call("- " + "📅" * 1200)
  raise "A single long entry must fit" unless notes.valid_encoding? && notes.bytesize == 3998 && play.length == 500

  _, notes, play = write_notes.call(heading)
  raise "Missing build label for an empty changelog" unless notes == "- Beta abc123" && play == notes
end

Dir.mktmpdir do |directory|
  action = YAML.load_file(File.expand_path("../../.github/actions/generate-changelog/action.yml", __dir__))
  command = action.dig("runs", "steps").filter_map { |step| step["run"] }.join("\n").lines
    .find { |line| line.include?("write-release-notes.rb") }
    .sub("scripts/ci/write-release-notes.rb", File.expand_path("write-release-notes.rb", __dir__))
  config = File.read(File.expand_path("../../cliff.toml", __dir__))

  Dir.chdir(directory) do
    git = ->(*arguments) { system("git", *arguments, exception: true) }
    write_notes = lambda do |range|
      system({ "range" => range, "label" => "Build" }, "bash", "-o", "pipefail", "-c", command, err: File::NULL, exception: true)
      File.read("build/release-notes/notes.txt", encoding: "UTF-8").lines(chomp: true)
    end

    git.call("init", "--quiet", "--initial-branch", "main")
    { "user.name" => "Test", "user.email" => "test@example.com", "commit.gpgsign" => "false",
      "core.hooksPath" => "/dev/null" }.each { |key, value| git.call("config", key, value) }
    File.write("cliff.toml", config)
    commit = ->(message) { git.call("commit", "--quiet", "--allow-empty", "--message", message) }

    commit.call("feat: Add the first screen")
    git.call("tag", "v0.1.0")
    commit.call("feat: Add the cast")
    git.call("tag", "v0.2.0-beta.1")
    commit.call("feat: Add a widget")

    expected = ["- Add a widget", "- Add the cast"]
    notes = write_notes.call("--unreleased")
    raise "A beta must list the changes from before the last beta: #{notes}" unless notes.sort == expected

    git.call("tag", "v0.2.0")
    notes = write_notes.call("--current")
    raise "A release must list the changes from before its last beta: #{notes}" unless notes.sort == expected
  end
end
