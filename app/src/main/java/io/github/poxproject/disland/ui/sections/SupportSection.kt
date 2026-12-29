/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.ui.sections

import io.github.poxproject.disland.ui.components.StudioCard
import io.github.poxproject.disland.util.safeStartActivity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import io.github.poxproject.disland.R
import io.github.poxproject.disland.ui.components.ClickableRowItem
import io.github.poxproject.disland.util.runCatchingLogged

@Composable
fun SupportSection() {
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StudioCard {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.support_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                ClickableRowItem(
                    label = stringResource(R.string.star_on_github),
                    subtitle = stringResource(R.string.star_on_github_desc),
                    icon = Icons.Rounded.Star,
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/POX-project/disland"))
                        runCatchingLogged("SupportSection", "Failed to open Star on GitHub link") {
                            context.safeStartActivity(intent)
                        } ?: Toast.makeText(context, "Cannot open link", Toast.LENGTH_SHORT).show()
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

                ClickableRowItem(
                    label = stringResource(R.string.request_feature),
                    subtitle = stringResource(R.string.request_feature_desc),
                    icon = Icons.Rounded.Feedback,
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/POX-project/disland/issues/new?template=feature_request.md"))
                        runCatchingLogged("SupportSection", "Failed to open Feature Request link") {
                            context.safeStartActivity(intent)
                        } ?: Toast.makeText(context, "Cannot open link", Toast.LENGTH_SHORT).show()
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

                ClickableRowItem(
                    label = stringResource(R.string.report_bug),
                    subtitle = stringResource(R.string.report_bug_desc),
                    icon = Icons.Rounded.BugReport,
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/POX-project/disland/issues/new?template=bug_report.md"))
                        runCatchingLogged("SupportSection", "Failed to open Bug Report link") {
                            context.safeStartActivity(intent)
                        } ?: Toast.makeText(context, "Cannot open link", Toast.LENGTH_SHORT).show()
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

                ClickableRowItem(
                    label = stringResource(R.string.license_title),
                    subtitle = stringResource(R.string.license_desc),
                    icon = Icons.Rounded.Gavel,
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/POX-project/disland/blob/main/LICENSE"))
                        runCatchingLogged("SupportSection", "Failed to open License link") {
                            context.safeStartActivity(intent)
                        } ?: Toast.makeText(context, "Cannot open link", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
}
