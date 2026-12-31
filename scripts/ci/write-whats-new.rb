# Write the Whats-New lines of a git-cliff context to build/release-notes/whats-new.txt.
# With --check <range>, report each wrong Whats-New line in the commits of a pull request instead.
require "fileutils"
require "json"
require "open3"

LINE_START = /^\s*what'?s[-_ ]?new(?:\s*:|.*\|)/i
MAX_TITLE_WORDS = 4
MAX_SENTENCE_WORDS = 15

def highlight_values(commit)
  (commit["footers"] || []).select { |footer| footer["token"].casecmp?("Whats-New") }.map do |footer|
    footer["separator"] == ":" ? footer["value"].strip : "Whats-New#{footer["separator"]}#{footer["value"]}"
  end
end

def parse(value)
  return if value.include?("\n") || value.start_with?("Whats-New #")

  title, sentence = value.split(" | ", 2).map(&:strip)
  [title, sentence] unless title.to_s.empty? || sentence.to_s.empty?
end

def read_commits(context)
  JSON.parse(context).flat_map { |release| release["commits"] }
end

def capture(*command)
  output, status = Open3.capture2(*command)
  abort "#{command.first(2).join(" ")} failed" unless status.success?
  output.force_encoding("UTF-8")
end

def value_problems(value)
  title, sentence = parse(value)
  return ["#{value.inspect} must be one line, written as Title | Sentence"] unless title

  { "title" => [title, MAX_TITLE_WORDS], "sentence" => [sentence, MAX_SENTENCE_WORDS] }.filter_map do |part, (text, limit)|
    count = text.split.size
    "The #{part} #{text.inspect} has #{count} words, and the limit is #{limit}" if count > limit
  end
end

def check(range)
  values = read_commits(capture("git", "cliff", range, "--context")).to_h { |commit| [commit["id"], highlight_values(commit)] }
  capture("git", "log", "--format=%H%n%B%x00", range).split("\0").flat_map do |entry|
    id, message = entry.strip.split("\n", 2)
    next [] unless id

    found = values.fetch(id, [])
    problems = found.flat_map { |value| value_problems(value) }
    if message.to_s.scan(LINE_START).size > found.size
      problems << "A Whats-New line has no colon, is not at the end of the message, or is in a commit that cliff.toml skips"
    end
    problems.map { |problem| "#{id[0, 9]}: #{problem}" }
  end
end

if ARGV.first == "--check"
  problems = check(ARGV.fetch(1))
  problems.each { |problem| puts "::error::#{problem}" }
  exit problems.empty?
end

values = read_commits(STDIN.read.force_encoding("UTF-8")).flat_map { |commit| highlight_values(commit) }
lines = values.filter_map do |value|
  highlight = parse(value)
  puts "::warning::Left out #{value.inspect}, because it is not written as Title | Sentence" unless highlight
  highlight&.join(" | ")
end.uniq

FileUtils.mkdir_p("build/release-notes")
File.write("build/release-notes/whats-new.txt", lines.map { |line| "#{line}\n" }.join)
