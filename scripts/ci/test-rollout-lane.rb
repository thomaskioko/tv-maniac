# Capture the options passed to supply without calling Google Play.
def default_platform(*); end
def desc(*); end
def private_lane(*); end
def error(*); end
def before_all(*); end
def after_all(*); end

def platform(name)
  yield if name == :android
end

def lane(name, &body)
  @promote = body if name == :promote
end

module UI
  def self.important(*); end
end

def supply(**options)
  raise @failure if @failure
  options
end

load File.expand_path("../../fastlane/Fastfile", __dir__)

%w[0.01 0.1 0.5 1.0].each do |rollout|
  options = @promote.call(from: "production", to: "production", rollout: rollout)
  # Supply only updates a release that is still rolling out when it gets no target track.
  raise "Raise the current production release to #{rollout}" unless options[:track] == "production" &&
    options[:rollout] == rollout && !options.key?(:track_promote_to)
  raise "Upload no new build" unless options[:skip_upload_apk] && options[:skip_upload_aab]
end

options = @promote.call(from: "internal", to: "production", rollout: "0.001")
raise "Keep promotion between tracks" unless options[:track] == "internal" && options[:track_promote_to] == "production"

@failure = "The rollout percentage is already set"
begin
  @promote.call(from: "production", to: "production", rollout: "0.1")
rescue RuntimeError => error
  failed = error.message == @failure
end
raise "A failed rollout must fail the job" unless failed
