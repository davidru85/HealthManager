#!/usr/bin/env ruby
# frozen_string_literal: true

# P11-01 evidence: compare the merged release manifest's Health Connect permissions against the
# ten-row draft table, and measure every draft justification. Run from the repository root after
# `./gradlew :app:processReleaseManifest`.
#
# It fails loudly when the manifest is missing: an absent merged manifest is not an empty permission
# set, and treating it as one would let a broken build look like a clean declaration.

require 'rexml/document'

MANIFEST = 'app/build/intermediates/merged_manifests/release/processReleaseManifest/AndroidManifest.xml'
LIMIT = 500

# The ten expected values come from P4-01. The draft texts are the ones recorded in PLAY_RELEASE.md.
EXPECTED = {
  'android.permission.health.READ_STEPS' =>
    'Reads step-count records so the Dashboard can show your daily total. Stored on this device; sent to an AI provider only for a report you ask for with cloud AI allowed.',
  'android.permission.health.READ_EXERCISE' =>
    'Reads exercise sessions to show today\'s sessions and the most recent one. Stored on this device; sent to an AI provider only for a report you ask for with cloud AI allowed.',
  'android.permission.health.READ_SLEEP' =>
    'Reads sleep sessions and stages to show last night\'s sleep. Stored on this device; sent to an AI provider only for a report you ask for with cloud AI allowed.',
  'android.permission.health.READ_WEIGHT' =>
    'Reads weight measurements to show the latest weight and its trend. Stored on this device; sent to an AI provider only for a report you ask for with cloud AI allowed.',
  'android.permission.health.READ_HEART_RATE' =>
    'Reads heart-rate samples to show today\'s average, minimum and maximum. Stored on this device; sent to an AI provider only for a report you ask for with cloud AI allowed.',
  'android.permission.health.READ_RESTING_HEART_RATE' =>
    'Optional. Reads resting heart rate and shows the day\'s mean resting value on the heart-rate card. Stored on this device; sent to an AI provider only for a report you ask for with cloud AI allowed.',
  'android.permission.health.READ_TOTAL_CALORIES_BURNED' =>
    'Reads total calories burned to show today\'s energy total on the Dashboard and in daily aggregates. Stored on this device; sent to an AI provider only for a report you ask for with cloud AI allowed.',
  'android.permission.health.READ_ACTIVE_CALORIES_BURNED' =>
    'Optional. Reads active calories as a secondary line beside the total. Declining it keeps the total-calories feature working. Stored on this device; sent to an AI provider only for a report you ask for with cloud AI allowed.',
  'android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND' =>
    'Optional. Refreshes the local copy periodically so the Dashboard is current when you open it. Declining it still syncs when the app is open.',
  'android.permission.health.READ_HEALTH_DATA_HISTORY' =>
    'Optional. Imports records older than the 30-day default, up to one year. Declining it still imports the most recent 30 days.'
}.freeze

unless File.file?(MANIFEST)
  warn "FAIL: merged manifest not found at #{MANIFEST}; run ./gradlew :app:processReleaseManifest"
  exit 2
end

doc = REXML::Document.new(File.read(MANIFEST))
actual =
  REXML::XPath.match(doc, '//uses-permission/@android:name')
       .map(&:value)
       .select { |name| name.start_with?('android.permission.health.') }
       .uniq
       .sort

expected = EXPECTED.keys.sort
missing = expected - actual
unexpected = actual - expected

puts "health permissions: #{actual.length}"
if missing.any? || unexpected.any?
  puts "  declared but not in the table: #{unexpected.join(', ')}" if unexpected.any?
  puts "  in the table but not declared: #{missing.join(', ')}" if missing.any?
end
puts "table differences: #{missing.empty? && unexpected.empty? ? 'none' : 'FOUND'}"

too_long = EXPECTED.reject { |_, text| text.length <= LIMIT }
EXPECTED.each { |perm, text| puts format('  %-58s %3d chars', perm.sub('android.permission.health.', ''), text.length) }

if too_long.any?
  puts "FAIL: #{too_long.keys.length} justification(s) exceed #{LIMIT} characters"
  exit 1
end

exit(missing.empty? && unexpected.empty? ? 0 : 1)
