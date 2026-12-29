# Capture the options passed to scan without starting Xcode.
require "fileutils"
require "tmpdir"

def default_platform(*); end
def desc(*); end
def private_lane(*); end
def error(*); end
def before_all(*); end
def after_all(*); end

def platform(name)
  yield if name == :ios
end

def lane(name, &body)
  @ui_tests = body if name == :ui_tests
end

def is_ci
  false
end

def run_tests(**options)
  options
end

module UI
  def self.user_error!(message)
    raise ArgumentError, message
  end
end

def expect_manifest_error(count)
  @ui_tests.call(prebuilt: true)
  raise "Accepted #{count} UI test manifests"
rescue ArgumentError => error
  raise unless error.message.include?("found #{count}")
end

fastfile = File.expand_path("../../fastlane/Fastfile", __dir__)
Dir.mktmpdir do |directory|
  Dir.mkdir("#{directory}/fastlane")
  Dir.chdir("#{directory}/fastlane") { load fastfile }
  products = "#{File.realpath(directory)}/derived_data/Build/Products"
  FileUtils.mkdir_p(products)
  FileUtils.touch("#{products}/Snapshots_Snapshots_iphonesimulator27.2.xctestrun")
  local = @ui_tests.call({})
  raise "Local UI tests must build" if local[:test_without_building] || local[:xctestrun]
  expect_manifest_error(0)

  manifest = "#{products}/tv-maniac_tv-maniac_iphonesimulator27.2-arm64.xctestrun"
  FileUtils.touch(manifest)
  options = @ui_tests.call(prebuilt: true)
  raise "Use the shared UI build" unless options[:test_without_building] && options[:xctestrun] == manifest &&
    options[:skip_package_dependencies_resolution]
  raise "Retry failed tests once" unless options[:number_of_retries] == 1

  FileUtils.touch("#{products}/tv-maniac_tv-maniac_iphonesimulator27.1-arm64.xctestrun")
  expect_manifest_error(2)
end
