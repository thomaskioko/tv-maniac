#!/usr/bin/env bash
set -euo pipefail
unset CDPATH

[ "$#" -eq 1 ] || { echo "Usage: scripts/open-package.sh <path-to-swift-package>" >&2; exit 1; }

package_dir="$(cd "$1" 2>/dev/null && pwd)" || { echo "Not a directory: $1" >&2; exit 1; }
[ -f "$package_dir/Package.swift" ] || { echo "No Package.swift in $package_dir" >&2; exit 1; }

package_name="$(sed -nE 's/.*name:[[:space:]]*"([^"]+)".*/\1/p' "$package_dir/Package.swift" | head -n1)"
[ -n "$package_name" ] || { echo "No package name in $package_dir/Package.swift" >&2; exit 1; }

scripts_dir="$(cd "$(dirname "$0")" && pwd)"
script_xml() { printf '%q' "$scripts_dir/$1" | sed -e 's/&/\&amp;/g' -e 's/</\&lt;/g' -e 's/>/\&gt;/g' -e 's/"/\&quot;/g'; }
build_script_xml="$(script_xml build-kmp-framework.sh)"
copy_script_xml="$(script_xml copy-preview-bundles.sh)"
scheme_dir="$package_dir/.swiftpm/xcode/xcshareddata/xcschemes"
mkdir -p "$scheme_dir"

cat > "$scheme_dir/$package_name.xcscheme" <<SCHEME
<?xml version="1.0" encoding="UTF-8"?>
<Scheme LastUpgradeVersion="2620" version="1.7">
   <BuildAction parallelizeBuildables="YES" buildImplicitDependencies="YES">
      <PreActions>
         <ExecutionAction ActionType="Xcode.IDEStandardExecutionActionsCore.ExecutionActionType.ShellScriptAction">
            <ActionContent title="Build Kotlin framework" scriptText="$build_script_xml&#10;">
               <EnvironmentBuildable>
                  <BuildableReference
                     BuildableIdentifier="primary"
                     BlueprintIdentifier="$package_name"
                     BuildableName="$package_name"
                     BlueprintName="$package_name"
                     ReferencedContainer="container:">
                  </BuildableReference>
               </EnvironmentBuildable>
            </ActionContent>
         </ExecutionAction>
      </PreActions>
      <PostActions>
         <ExecutionAction ActionType="Xcode.IDEStandardExecutionActionsCore.ExecutionActionType.ShellScriptAction">
            <ActionContent title="Copy string bundles into previews" scriptText="$copy_script_xml&#10;">
               <EnvironmentBuildable>
                  <BuildableReference
                     BuildableIdentifier="primary"
                     BlueprintIdentifier="$package_name"
                     BuildableName="$package_name"
                     BlueprintName="$package_name"
                     ReferencedContainer="container:">
                  </BuildableReference>
               </EnvironmentBuildable>
            </ActionContent>
         </ExecutionAction>
      </PostActions>
      <BuildActionEntries>
         <BuildActionEntry buildForTesting="YES" buildForRunning="YES" buildForProfiling="YES" buildForArchiving="YES" buildForAnalyzing="YES">
            <BuildableReference
               BuildableIdentifier="primary"
               BlueprintIdentifier="$package_name"
               BuildableName="$package_name"
               BlueprintName="$package_name"
               ReferencedContainer="container:">
            </BuildableReference>
         </BuildActionEntry>
      </BuildActionEntries>
   </BuildAction>
</Scheme>
SCHEME

xed "$package_dir"
