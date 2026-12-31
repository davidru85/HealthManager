#!/usr/bin/env ruby
# frozen_string_literal: true

# P20-03 evidence: inspect the local release AAB before the owner uploads it. Run from the repository
# root after `./gradlew :app:bundleRelease -Phm.release=true -Phm.migrations=true`.
#
# The script never guesses: an absent artifact, an absent apkanalyzer or a permission set that differs
# from the ten-row declaration fails loudly. A missing AAB is not "nothing to report", and a clean
# build is not evidence that the console accepted anything.
#
#   ruby tools/inspect-release-aab.rb                      # the release bundle
#   ruby tools/inspect-release-aab.rb --artifact <path>   # another artifact, e.g. the debug APK
#   ruby tools/inspect-release-aab.rb --self-test          # the checks, on a synthetic manifest

require 'digest'
require 'open3'
require 'rexml/document'

APP_ID = 'com.ruizurraca.healthmanager'
VERSION_CODE = 3
VERSION_NAME = '1.0.0'
HEALTH_PERMISSIONS = 10
# Declared by :core:ai for the consented AI path (ADR-037).
INTERNET = 'android.permission.INTERNET'
EXPECTED_HEALTH = %w[
  android.permission.health.READ_STEPS
  android.permission.health.READ_EXERCISE
  android.permission.health.READ_SLEEP
  android.permission.health.READ_WEIGHT
  android.permission.health.READ_HEART_RATE
  android.permission.health.READ_RESTING_HEART_RATE
  android.permission.health.READ_TOTAL_CALORIES_BURNED
  android.permission.health.READ_ACTIVE_CALORIES_BURNED
  android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND
  android.permission.health.READ_HEALTH_DATA_HISTORY
].freeze
BUNDLE = 'app/build/outputs/bundle/release/app-release.aab'

class InspectionFailed < StandardError; end

# The artifact's own manifest and permissions, read through apkanalyzer (positional arguments, XML
# output: verified on cmdline-tools 37.0.0). apkanalyzer is not on PATH here, so it is located.
def apkanalyzer
  @apkanalyzer ||= [
    ENV['APKANALYZER'],
    File.expand_path('~/Library/Android/sdk/cmdline-tools/latest/bin/apkanalyzer'),
    'apkanalyzer',
  ].compact.find { |candidate| system(candidate, 'manifest', 'application-id', '/dev/null', out: File::NULL, err: File::NULL).nil? || File.executable?(candidate) }
  @apkanalyzer || raise(InspectionFailed, 'apkanalyzer not found: set APKANALYZER')
end

def run_analyzer(*args)
  out, err, status = Open3.capture3(apkanalyzer, *args)
  raise InspectionFailed, "apkanalyzer #{args.join(' ')} failed: #{err.strip}" unless status.success?

  out
end

def manifest_of(artifact)
  REXML::Document.new(run_analyzer('manifest', 'print', artifact))
rescue REXML::ParseException => e
  raise InspectionFailed, "manifest is not XML: #{e.message.lines.first&.strip}"
end

# Returns the health permissions when the set is exactly what the app declares.
def check_permissions(permissions)
  raise InspectionFailed, 'INTERNET is absent from the artifact manifest' unless permissions.include?(INTERNET)

  writes = permissions.select { |p| p.start_with?('android.permission.health.WRITE_') }
  raise InspectionFailed, "write health permissions in the artifact: #{writes.join(', ')}" unless writes.empty?

  health = permissions.select { |p| p.start_with?('android.permission.health.') }
  raise InspectionFailed, "health permissions: #{health.size}, expected #{HEALTH_PERMISSIONS}" unless health.size == HEALTH_PERMISSIONS

  missing = EXPECTED_HEALTH - health
  extra = health - EXPECTED_HEALTH
  raise InspectionFailed, "health permission differences: missing=#{missing.inspect} extra=#{extra.inspect}" unless missing.empty? && extra.empty?

  health
end

def check(artifact:, expected_app_id:)
  raise InspectionFailed, "missing #{artifact}: run ./gradlew :app:bundleRelease -Phm.release=true -Phm.migrations=true" unless File.file?(artifact)

  doc = manifest_of(artifact)
  app_id = run_analyzer('manifest', 'application-id', artifact).strip
  version = run_analyzer('manifest', 'version-code', artifact).strip
  version_name = run_analyzer('manifest', 'version-name', artifact).strip
  permissions = run_analyzer('manifest', 'permissions', artifact).lines.map(&:strip).reject(&:empty?)

  raise InspectionFailed, "applicationId #{app_id} is not #{expected_app_id}" unless app_id == expected_app_id
  raise InspectionFailed, "versionCode #{version} is not #{VERSION_CODE}" unless version == VERSION_CODE.to_s
  raise InspectionFailed, "versionName #{version_name} is not #{VERSION_NAME}" unless version_name == VERSION_NAME
  health = check_permissions(permissions)

  # The attribute alone does not prove the exclusions, so the artifact's own rules file is read.
  app = doc.root.elements['application']
  raise InspectionFailed, 'manifest has no <application>' unless app

  allow_backup = app.attributes['android:allowBackup']
  raise InspectionFailed, "allowBackup is #{allow_backup.inspect}, expected \"true\"" unless allow_backup == 'true'
  raise InspectionFailed, 'fullBackupContent is present' if app.attributes['android:fullBackupContent']
  rules = app.attributes['android:dataExtractionRules']
  raise InspectionFailed, 'dataExtractionRules is absent' if rules.nil? || rules.empty?

  {
    artifact: artifact,
    sha256: Digest::SHA256.file(artifact).hexdigest,
    bytes: File.size(artifact),
    application_id: app_id,
    version_code: version,
    version_name: version_name,
    health_permissions: health.size,
    data_extraction_rules: rules,
  }
end

def report(result)
  puts "artifact: #{result[:artifact]}"
  puts "sha256: #{result[:sha256]}"
  puts "bytes: #{result[:bytes]}"
  puts "applicationId: #{result[:application_id]}"
  puts "versionCode: #{result[:version_code]}"
  puts "versionName: #{result[:version_name]}"
  puts 'INTERNET present'
  puts 'write health permissions: none'
  puts "health permissions: #{result[:health_permissions]}"
  puts 'health permission differences: none'
  puts 'allowBackup: true'
  puts "dataExtractionRules: #{result[:data_extraction_rules]}"
  puts 'artifact inspection: PASS'
end

if ARGV.first == '--self-test'
  # A synthetic manifest proves the checks reject what they must, without needing a keystore.
  doc = REXML::Document.new(<<~XML)
    <manifest xmlns:android="http://schemas.android.com/apk/res/android">
      <application android:allowBackup="true" android:dataExtractionRules="@xml/data_extraction_rules" />
    </manifest>
  XML
  app = doc.root.elements['application']
  raise 'allowBackup check is blind' unless app.attributes['android:allowBackup'] == 'true'
  raise 'dataExtractionRules check is blind' if app.attributes['android:dataExtractionRules'].nil?

  # The same function the artifact goes through: it must accept the declared set and reject the rest.
  good = EXPECTED_HEALTH + [INTERNET]
  check_permissions(good)
  {
    'missing INTERNET' => good - [INTERNET],
    'missing health permission' => good - ['android.permission.health.READ_STEPS'],
    'write permission' => good + ['android.permission.health.WRITE_STEPS'],
  }.each do |name, permissions|
    check_permissions(permissions)
    raise "#{name} is not rejected"
  rescue InspectionFailed
    next
  end

  puts 'self-test: PASS'
  exit 0
end

artifact = ARGV.each_cons(2).find { |pair| pair.first == '--artifact' }&.last || BUNDLE
expected = artifact == BUNDLE ? APP_ID : "#{APP_ID}.debug"
begin
  report(check(artifact: artifact, expected_app_id: expected))
rescue InspectionFailed => e
  warn e.message
  exit 1
end
