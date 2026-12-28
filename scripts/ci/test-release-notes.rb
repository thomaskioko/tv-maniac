require "tmpdir"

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
