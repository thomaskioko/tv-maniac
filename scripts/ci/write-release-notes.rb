# Read git-cliff's Markdown from stdin. Keep the full list for the GitHub release.
require "fileutils"

def fit_notes(notes, limit)
  return notes if notes.length <= limit

  # Keep whole entries unless the first one alone exceeds the limit.
  prefix = notes[0, limit]
  lines = prefix.rpartition("\n").first
  lines.empty? ? prefix : lines
end

markdown = STDIN.read
entries = markdown.lines.grep(/^- /)
if entries.empty?
  entries << "- #{ARGV.fetch(0)}\n"
  markdown = "#{markdown.rstrip}\n\n#{entries.first}"
end

notes = entries.join.gsub("**", "").strip
# Fastlane measures TestFlight notes in UTF-8 bytes. Play counts characters.
tester_notes = fit_notes(notes.b, 4000).force_encoding("UTF-8").scrub("")
directory = "build/release-notes"
FileUtils.mkdir_p("#{directory}/play/en-US/changelogs")
File.write("#{directory}/CHANGELOG.md", markdown)
File.write("#{directory}/notes.txt", tester_notes)
File.write("#{directory}/play/en-US/changelogs/default.txt", fit_notes(notes, 500))
