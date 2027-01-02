# Tv Maniac feature map

Use the task names to find a route from Discover, Up Next, My Shows or Profile, the main tabs on Android and iOS. Labels are the English strings the app shows.

[Discovery](#discovery) · [Tracking and progress](#tracking-and-progress) · [Accounts and lists](#accounts-and-lists) · [Settings and system entry points](#settings-and-system-entry-points)

## Discovery

| Feature | User flow |
|---|---|
| Browse featured shows | In Discover, swipe the featured carousel and tap a title to open its details. Back returns to Discover. |
| Explore a collection | In Discover, tap See All beside Trending Today, Popular or Top Rated to open a page with one row for each genre. Tap a genre chip to go to its row, and See All beside a row to open its full list. See All beside Coming Soon opens a page with one row for this month and each of the next four, with the same chips, and See All beside a month opens its full list. Tap a poster to open that show. |
| Browse Up Next or Start Watching | In Discover, tap See All beside Up Next or Start Watching to open that list. Select a card to see the episode or show. These rows depend on tracking data. |
| Search by title | Tap Search in Discover, enter a title and select a result to open the show. Return to Search to reuse or clear recent searches. |
| Browse a genre | In Discover, open Search and choose a genre to see its shows. Under Category, choose Popular, Trending, Top Rated or Most Watched to change the list, then tap a poster to open details. |
| Find cast, streaming providers and similar shows | Open a show poster to see its synopsis, cast, genres and Where to Watch providers. In Cast & crew, tap Crew to see the crew by department. On the Cast tab, tap the list button to show the cast as cards or as a list. Tap See All to open the full cast and crew, and type a name, a character or a job to filter the rows. Tap a cast card, a cast row or a crew row to open the person sheet, with the photo, the role and episode count in this show, the birth line, the biography and Other shows. In the full list, the person sheet takes the place of the list. Tap the biography, or Show more on iOS, to expand it, and tap one of the other shows to open its details. Select a show in Similar Shows or Recommendations to open its details. Recommendations leaves out the shows that are in Similar Shows. Providers vary by title and region. Where to Watch is below the Track, Add to list and More buttons, and each card shows a service and its offers, such as Free or With Ads. |
| Watch trailers | In Show Details, select a trailer. On Android the Trailers screen opens with the player and More Trailers. On iOS the trailer plays in Show Details; tap See All beside Trailers to open the Trailers screen. |
| Explore a season | Tap a season in Show Details to see its episodes and artwork. Tap the season image to open the gallery. Tap a cast card to open the person sheet. A season with no announced episodes shows a message in place of the episodes. |
| Read about an episode | Follow a `tvmaniac://episode` link. Swipe the image to move between the episodes of the season. Tap the season and episode label to open Go to episode: choose a season, pick Numbers or Images, and tap an episode. Below the image are the title, score, air date, runtime, overview, cast and crew. Tap the check button to mark the episode. Watch history lists each watch, with a menu to change its date or remove it, and Watch again adds a play. Tap the show name to open the show, or the season link to open the season. |

## Tracking and progress

| Feature | User flow |
|---|---|
| Track a show | In Show Details, tap Track. The action changes to Stop Tracking, and the show appears in My Shows. When an episode has aired, the next one appears in Up Next: the first episode of a new show, under Start Watching, or the episode after the last one watched. |
| Stop tracking a show | In Show Details, tap Stop Tracking. The show leaves Up Next and Continue Watching, and existing episode watch history is kept. |
| Organize My Shows | Switch between Continue Watching and Start Watching. On Continue Watching, search, sort or change the layout to change which cards appear and how they are arranged. Pull to refresh. |
| Start a planned show | Open My Shows → Start Watching. Tap a planned title to open its show details. |
| Advance an episode | Open the Up Next tab and mark an episode watched. The row turns green with Watched and the episode, then the progress count advances and the next episode appears when available. The show keeps its place and its group, also after a mark from its menu. Up Next sorts again when you pull to refresh, change the sort, or leave and come back. Continue Watching (list layout) and the Compact continue tracking cards turn green in the same way. A Detailed or Poster continue tracking card fills its check and does not turn green. In Show Details, the continue tracking cards open at the episode after the last watched one. The cards slide to the next episode after 0.8 seconds in the Compact style and after half a second in the other two, or when a slower save ends and the list has the mark, also when a new season starts. A failed save sets the card back at once, and the cards do not move on to the next episode. After the last episode of the latest season, they go to its first unwatched episode, or to its first card when every episode is watched. A green row takes no tap and no hold. Tap the episode row to open the episode. The check of a Detailed or Compact Up Next card in Discover marks the episode too. The card turns green in every style, also after a mark from the episode sheet, and after 0.8 seconds the next episode of the show takes its place, or the card leaves the row when the show has no other. The row sorts again when you leave Discover and come back. |
| Change the style of the continue tracking cards | Open a tracked show and tap the icon after Continue Tracking. The cards go from Detailed to Compact, to Poster and back to Detailed. Each show and Discover Up Next use the chosen style. The page Profile → Settings → Layout → Episode cards has the same three choices, Detailed, Compact and Poster, with a live preview of the chosen card. |
| Sort Up Next | In the Up Next tab, open the sort control and choose Last Watched or Air Date. The episode order changes inside each group: the started shows, then Start Watching. |
| Open an episode | Tap an episode in the Up Next tab, Continue Watching (list and detailed layouts, and the compact layout on iOS), Season Details, a continue tracking card, Up Next in Discover, Calendar or Recently Watched on Profile. The episode screen opens with watched state, rating, and links to the show and season. A calendar or recently watched episode that is not saved yet opens the show. A show title still opens the show. |
| Open the episode menu | Press and hold an episode in the Up Next tab, Continue Watching (list layout), Season Details, a continue tracking card or Calendar. The More button of a Detailed continue tracking card opens the same menu. The menu offers Mark watched or unwatched, Mark up to here, Mark season watched, Open show, Open season, Rate episode and Stop Tracking, as they apply to the episode. Mark up to here and Mark season watched ask for confirmation with the number of episodes. |
| Open the episode sheet | In Discover, press and hold an Up Next card. The More button of a Detailed card opens it too. The sheet offers Mark watched, Rate episode, Open show, Open season and Unfollow show. A tap on the card opens the episode screen. |
| Mark earlier episodes watched | Mark a later episode or season watched in Season Details. In Mark Previous Episodes? or Mark Previous Seasons?, choose Mark All or Just This One. |
| Unmark an episode or season | Tap the watched control of a watched episode, or the season watch action, and confirm Mark Episode as Unwatched? or Mark as unwatched. The watched totals go down. |
| Record a watch date | Press and hold the watched control beside an episode in Season Details for a tracked show, in the Up Next tab, or on a continue tracking card. In the date sheet, choose Just now, Air date, Same time as the episode before, Very long time ago or Pick a date & time, then tap Mark watched. The episode is marked watched with that choice. Closing the sheet saves nothing. With Custom watch date on, a tap on the watched control of an unwatched episode in Season Details, Up Next, Continue Watching or a continue tracking card opens the same sheet. The check of a Detailed or Compact Up Next card in Discover does the same, on a hold and with Custom watch date on. |
| Mark a season or an entire show watched | Use the watch action in Season Details, or Show Details → More → Mark show as watched. Confirm the scope and watch date when prompted. The watched totals update. |
| Rewatch a show | With multiple plays enabled, open More on an eligible followed show and choose Watch again to start the rewatch confirmation. |
| Rate a show, season or episode | Open the rating sheet from the show, season or episode. Choose a score to save it. Reopen the sheet to change or clear the rating. |
| Catch up after going offline | With a connected account, mark an episode watched offline. Progress updates locally and syncs to the provider after reconnection. A No Internet Connection! banner shows while offline and Back Online! after. |
| See the next episode of each tracked show | Open Up Next → Upcoming. Each tracked show with a future episode has one row, under This Week, Next Week or its month. It needs no account. Tap a row to open the show. The page is on Android only for now. |
| See upcoming air dates | Open Up Next → Calendar and change the week to see its scheduled episodes. Signed out, it shows Sign in to see your calendar. Calendar is a Premium feature. |

## Accounts and lists

| Feature | User flow |
|---|---|
| Sign in to Trakt or Simkl | In Profile, choose a provider and complete sign-in. The app returns to the connected profile. |
| Sign out of an account | Profile → Settings → Account. Select the connected account and confirm logout. Profile returns to its signed-out state. |
| Change sync provider | While signed in, and with the Account Switch feature flag on, open Account settings and select the provider to use. Resolve the pending-changes prompt if it appears. |
| See your watch totals | Open Profile to see Shows Watched, Episodes Watched and Watch Time, the Recently Watched and Favorites rows, and the In Progress or Completed filter. |
| Browse your lists | Profile → Lists → View. Select a list to open its shows. |
| Add a show to a list | Show Details → Add To List. Select an existing list, or choose Create a List, enter its name and select the new list. A local list also works when signed out. |
| Remove a show from a list | In Profile, open the list and press and hold a show. On iOS, choose Remove in the context menu. Confirm removal. The show disappears from that list. |
| Rename a list | Profile → open the list → List options (the ⋯ icon) → Rename. Enter the new name and save. The list title changes. |
| Delete a list | Profile → open the list → List options (the ⋯ icon) → Delete list. Confirm Delete to remove the list. Its shows stay in the library. |
| Inspect watch history | Open Profile → Statistics to see watch history and breakdowns. Select a show to open its details. A free account sees a locked state when premium gating is on. |

## Settings and system entry points

Open Settings from Profile unless the flow starts at a system surface.

| Feature | User flow |
|---|---|
| Change theme or image quality | Profile → Settings → Appearance. Select a theme or image quality. The app keeps the selection when you return. Custom themes are a Premium feature. |
| Customize layout and posters | Profile → Settings → Layout. Change the season order, Hide Spoilers, turn the movement of the show header image on or off (Android only), choose Discover sections, adjust font size, set Poster style, choose the Episode cards style or turn Haptic feedback on or off. Return to the affected screen to see the change. |
| Change tracking or trailer preferences | Profile → Settings → Behavior. Set Special Seasons, Custom watch date, Quick Rate, multiple plays, Sync & Update, Trailers and Show What's New. |
| Receive episode notifications | Profile → Settings → Notifications → Episode Notifications. Choose Enable Notifications in the prompt, then allow the system permission. Tapping an episode notification opens the episode, or the show when the episode is not saved yet. Episode Notifications is a Premium feature. |
| Change crash reporting or open the privacy policy | Profile → Settings → Privacy. Change crash reporting or select Privacy Policy to open the policy. |
| Find the app version and acknowledgements | Profile → Settings → Info for the version and Source Code. Open Licenses & Attribution for data sources and acknowledgements. |
| What's New | After an update with new highlights, the next normal start opens a full screen with the version and only the new highlights. Continue or the close icon closes it, and so does back on Android. A line below Continue names Settings → Behavior, where the Show What's New switch is. On iOS at accessibility text sizes the line follows the highlights. Closing the screen stops it from opening again. A new install does not see it. A link, an episode notification or another prompt goes first, and the screen waits for the next normal start. |
| Change log | Profile → Settings → Info → Change log opens a timeline of the versions, the newest first and marked Latest. Each version has its date, and each change has the label New, Improved or Fixed, a title and a sentence. The back arrow or back returns to the Info page. The row is hidden when the build has no change log. |
| Save a backup | Profile → Settings → Backup & restore → Save a backup, or Back up now when automatic backup is on. Choose a destination when prompted. The app reports Backup saved after writing the file. Backup is a Premium feature. |
| Restore a backup | Profile → Settings → Backup & restore → Restore a backup. Choose a file and confirm Restore. With a connected account, the confirmation offers Restore locally or a restore that also syncs with the provider. The app shows a summary when the restore finishes. |
| Schedule automatic backups | Profile → Settings → Backup & restore. Enable Automatic backup and select the interval under How often. Use Backup location and File name to choose where scheduled copies are saved. |
| See progress on the home screen | Add the Up Next or Next Episode widget from the system widget picker. It shows tracked episodes. iOS offers small, medium and large sizes. Change its look in Profile → Settings → Widget appearance. |
| Go through onboarding | Launch the app for the first time, or for the first time after the update that adds onboarding. Go through Welcome, Theme, Notifications, Crash reports and Sign in, or choose Continue without an account. A signed-in user does not see Sign in. Discover opens, and onboarding does not show again. |
| Open the app from a link | Follow a `tvmaniac://show` or `tvmaniac://episode` link from outside the app to open that show or episode, on Android and iOS. An episode link opens the episode screen. When the episode is not saved yet, the link opens the show. Account sign-in returns to the app through `tvmaniac://auth/trakt` or `tvmaniac://auth/simkl`. |
| Inspect gated features | With premium gating enabled and a free account, open Calendar, Statistics, a locked My Shows layout, Episode Notifications, custom themes or Backup to see the locked state or the Premium prompt. |

**Debug builds.** Tap the version in Profile → Settings → Info six times to open the debug menu. It exposes account simulation, feature flags, sync triggers, notification diagnostics and test errors. [Debug controls](../features/debug) · [Feature flags](../features/feature-flags)

[Integration test coverage](integration-test-coverage.md) lists the integration tests for each feature. App revision surveyed: `754c21dc0dac`.
