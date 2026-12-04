package com.avi.peek.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.avi.peek.BuildConfig
import com.avi.peek.R
import com.avi.peek.di.ServiceLocator
import com.avi.peek.ui.components.SimpleTopBar
import com.avi.peek.util.openUrl
import com.avi.peek.util.shareText

private const val TELEGRAM = "https://t.me/avithegod_github"
private const val GITHUB = "https://github.com/AviTheGod2010/peek"
private const val ISSUES = "$GITHUB/issues/new"
private const val FEATURE = "$GITHUB/issues/new?labels=enhancement"
private const val PROFILE = "https://github.com/AviTheGod2010"

@Composable
fun SupportScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val shareText = stringResource(R.string.support_share_text, GITHUB)
    val shareTitle = stringResource(R.string.support_share)
    Column(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        SimpleTopBar(
            title = stringResource(R.string.support_title),
            subtitle = stringResource(R.string.support_subtitle),
            onBack = onBack,
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(20.dp)) {
                    // Decorative: the headline below names the community.
                    Icon(
                        Icons.Rounded.Groups,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        stringResource(R.string.support_hero_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.support_hero_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { context.openUrl(TELEGRAM) },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                        ),
                    ) {
                        // Decorative: the button's text is its accessible name.
                        Icon(
                            Icons.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.support_join_telegram))
                    }
                }
            }

            SectionLabel(stringResource(R.string.support_section_feedback))
            SupportRow(Icons.Rounded.BugReport, stringResource(R.string.support_report_bug), stringResource(R.string.support_report_bug_subtitle)) {
                context.openUrl(ISSUES)
            }
            SupportRow(Icons.Rounded.Lightbulb, stringResource(R.string.support_suggest_feature), stringResource(R.string.support_suggest_feature_subtitle)) {
                context.openUrl(FEATURE)
            }
            SupportRow(Icons.Rounded.MailOutline, stringResource(R.string.support_contact), stringResource(R.string.support_contact_subtitle)) {
                context.openUrl(TELEGRAM)
            }
            SupportRow(Icons.Rounded.Forum, stringResource(R.string.support_community), stringResource(R.string.support_community_subtitle)) {
                context.openUrl(TELEGRAM)
            }

            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            )
            Spacer(Modifier.height(10.dp))

            SectionLabel(stringResource(R.string.support_section_project))
            SupportRow(Icons.Rounded.StarBorder, stringResource(R.string.support_star), stringResource(R.string.support_star_subtitle)) {
                context.openUrl(GITHUB)
            }
            SupportRow(Icons.Rounded.Code, stringResource(R.string.support_source), stringResource(R.string.support_source_subtitle)) {
                context.openUrl(GITHUB)
            }
            SupportRow(Icons.Rounded.Public, stringResource(R.string.support_more_projects), stringResource(R.string.support_more_projects_subtitle)) {
                context.openUrl(PROFILE)
            }
            SupportRow(Icons.Rounded.Share, stringResource(R.string.support_share), stringResource(R.string.support_share_subtitle)) {
                context.shareText(shareText, shareTitle)
            }

            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            )
            Spacer(Modifier.height(10.dp))

            SectionLabel(stringResource(R.string.support_section_app))
            if (!BuildConfig.DEBUG) {
                SupportRow(
                    Icons.Rounded.Refresh,
                    stringResource(R.string.support_check_updates),
                    stringResource(R.string.support_current_version, BuildConfig.VERSION_NAME),
                ) {
                    ServiceLocator.updateController.check(manual = true)
                }
            }

            Spacer(Modifier.height(22.dp))
            // Decorative: the footer line below carries the message.
            Icon(
                Icons.Rounded.Favorite,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.CenterHorizontally).size(20.dp),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.support_footer),
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 6.dp, top = 18.dp, bottom = 8.dp),
    )
}

@Composable
private fun SupportRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            // There are no icon-only buttons here: merging the row makes the
            // title and subtitle the announced label of the whole click target.
            .semantics(mergeDescendants = true) { role = Role.Button }
            .padding(horizontal = 10.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            // Decorative: the row's title and subtitle describe the action.
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // Decorative affordance; the row itself is already a labelled button.
        Icon(
            Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}
