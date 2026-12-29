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
  @snapshots = body if name == :snapshot_tests
  @build = body if name == :build_tvmaniac
end

def is_ci
  false
end

def run_tests(**options)
  @calls << options
  options
end

module UI
  def self.user_error!(message)
    raise ArgumentError, message
  end
end

def expect_manifest_error(lane, count)
  lane.call(prebuilt: true)
  raise "Accepted #{count} test manifests"
rescue ArgumentError => error
  raise unless error.message.include?("found #{count}")
end

fastfile = File.expand_path("../../fastlane/Fastfile", __dir__)
Dir.mktmpdir do |directory|
  Dir.mkdir("#{directory}/fastlane")
  Dir.chdir("#{directory}/fastlane") { load fastfile }
  @calls = []
  reuse = "TVMANIAC_REUSE_TEST_FRAMEWORKS=YES"
  @build.call({})
  raise "Always prepare the app frameworks" if @calls.first[:xcargs].include?(reuse)
  raise "Only build the app by default" unless @calls.map { |call| call[:scheme] } == ["tv-maniac"]
  @calls.clear
  @build.call(snapshots: "true")
  raise "Build the app before snapshots" unless @calls.map { |call| call[:scheme] } == %w[tv-maniac Snapshots]
  raise "Only clean the first build" unless @calls.first[:clean] && !@calls.last[:clean]
  raise "Prepare the frameworks in the first scheme" if @calls.first[:xcargs].include?(reuse)
  raise "Reuse them only in the second scheme" unless @calls.last[:xcargs] == "#{@calls.first[:xcargs]} #{reuse}"
  @calls.each do |call|
    raise "Reuse products and package checkouts" unless call[:build_for_testing] &&
      call[:derived_data_path] == DERIVED_DATA_PATH && call[:cloned_source_packages_path] == SOURCE_PACKAGES_PATH
    raise "Avoid separate package and settings lookups" unless call[:skip_package_dependencies_resolution] &&
      call[:disallow_xcodebuild_settings_lookup] && call[:app_name] && call[:deployment_target_version] && call[:devices]
  end

  products = "#{File.realpath(directory)}/derived_data/Build/Products"
  FileUtils.mkdir_p(products)
  @calls.clear
  @snapshots.call({})
  raise "Standalone snapshots must prepare frameworks" if @calls.first[:xcargs].include?(reuse)
  raise "Local snapshots must build first" unless @calls.length == 2 && @calls.first[:build_for_testing] &&
    @calls.last[:test_without_building] && !@calls.last[:xctestrun]
  expect_manifest_error(@snapshots, 0)
  snapshots = "#{products}/Snapshots_Snapshots_iphonesimulator27.2.xctestrun"
  FileUtils.touch(snapshots)
  local = @ui_tests.call({})
  raise "Local UI tests must build" if local[:test_without_building] || local[:xctestrun]
  expect_manifest_error(@ui_tests, 0)

  manifest = "#{products}/tv-maniac_tv-maniac_iphonesimulator27.2-arm64.xctestrun"
  FileUtils.touch(manifest)
  options = @ui_tests.call(prebuilt: true)
  raise "Use the shared UI build" unless options[:test_without_building] && options[:xctestrun] == manifest &&
    options[:skip_package_dependencies_resolution]
  raise "Retry failed tests once" unless options[:number_of_retries] == 1

  FileUtils.touch("#{products}/tv-maniac_tv-maniac_iphonesimulator27.1-arm64.xctestrun")
  expect_manifest_error(@ui_tests, 2)

  @calls.clear
  options = @snapshots.call(prebuilt: "true")
  raise "Use only the snapshot manifest" unless @calls.one? && options[:xctestrun] == snapshots &&
    options[:test_without_building] && options[:skip_package_dependencies_resolution] &&
    options[:disallow_xcodebuild_settings_lookup] && !options[:cloned_source_packages_path]
  raise "Keep snapshot workers and reports" unless options[:concurrent_workers] == 2 &&
    options[:parallel_testing] && options[:result_bundle] && options[:number_of_retries] == 2
  FileUtils.touch("#{products}/Snapshots_Snapshots_iphonesimulator27.1.xctestrun")
  expect_manifest_error(@snapshots, 2)
end
