package app.benchjot.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.benchjot.BuildConfig

// The signed-out landing, as the web's src/app/page.tsx: the promise, the app itself (its real
// screens, the web's public/showcase/*-phone.webp, copied into assets/showcase by
// scripts/web-fixtures.mjs), a tour of its parts, four points and one way to start. Same words, same
// order; only "in the browser" reads "on your phone", and the web's Android point is the web here.

private class TourScreen(val label: String, val title: String, val text: String, val image: String)

private val SCREENS = listOf(
    TourScreen("Assistant", "An assistant in every note", "Ask in words. It writes cells, runs them, reads the error when one fails and fixes the cause, finds real data, and writes up the result. Undo takes all of it back. Sonnet or Haiku, chosen under the chat box.", "note-assistant"),
    TourScreen("Run", "Code, run and result together", "Python runs on your phone. Anything heavier goes to a server, with a GPU when the code needs one, and keeps going after you close the app. Every table and figure is kept with the run.", "note-cell"),
    TourScreen("Experiment tracking", "Every run, side by side", "End a cell with log(accuracy=acc, lr=lr) and each run joins the note's Runs table and chart. Tick two to see what changed.", "note-runs"),
    TourScreen("Models", "Find a model, train it, ship it", "Search Hugging Face and get a model into your lab. Train it in a cell and watch the loss fall as it runs. Try it with a prompt, then download it or push it to your Hugging Face.", "models"),
    TourScreen("Data", "Real data from five platforms", "Search Hugging Face, Zenodo, OpenML, Harvard Dataverse and figshare at once, upload a file, or add one by its address. Any cell opens it by name; save_data() keeps what a cell downloads.", "data"),
    TourScreen("Figures", "Every figure in one place", "Plots, charts and animations from all your notes, searchable. Each opens at its cell and downloads as PNG, JPG, WebP, SVG or PDF.", "figures"),
    TourScreen("Research map", "See how your work connects", "Links, sub-notes and new attempts, drawn as a map. Filled dots worked, red ones failed, hollow ones aren't marked yet.", "map"),
    TourScreen("Notes", "One note per experiment", "Projects, pinned notes, notes shared with you, and search across titles, notes and code. The same notes on the web, and offline here.", "notes"),
)

private val POINTS = listOf(
    "Seven languages" to "Python runs on your phone and on a server; R in the web app's browser or on a server. C, C++, Fortran, Julia and MATLAB code (through GNU Octave) run on a server. Only Python can use a GPU.",
    "Share a note" to "By username, or with a link anyone can open. You choose whether they see the code.",
    "Export" to "A whole note as a Jupyter notebook, a web page or Markdown.",
    "Web" to "The same notes in any browser, at benchjot.vercel.app.",
)

@Composable
fun LandingScreen(onSignUp: () -> Unit, onSignIn: () -> Unit) {
    val uri = LocalUriHandler.current
    val scroll = rememberRestoredScrollState("landing")
    PageColumn(Modifier.fillMaxSize().verticalScroll(scroll), maxWidth = 440.dp) {
        // Header: logo left, Sign in right (the web's landing header).
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Logo()
            TextBtn("Sign in", onSignIn, strong = true)
        }

        // The promise: the web's headline, its second line muted.
        val headline = Type.h1.copy(fontSize = 42.sp, lineHeight = 1.04.em)
        Column(Modifier.fillMaxWidth().padding(top = 32.dp)) {
            Text("Run the experiment.", style = headline, color = t.fg)
            Text("Keep what happened.", style = headline, color = t.muted)
            Text(
                "Write what you expect, run your code on your phone or on a GPU, and keep every run, figure and result in one note. When you want help, the Assistant can write code, fix errors and find data.",
                Modifier.padding(top = 16.dp), style = Type.body.copy(fontSize = 16.sp, lineHeight = 1.6.em), color = t.muted,
            )
            Gap(28.dp)
            FilledBtn("Start free", onSignUp, Modifier.fillMaxWidth())
            TextBtn("Sign in", onSignIn, Modifier.fillMaxWidth(), strong = true, center = true)
            Text("No card. 50 AI requests and 10 GPU runs a day.", Modifier.fillMaxWidth().padding(top = 8.dp), style = Type.xs, color = t.faint, textAlign = TextAlign.Center)
        }

        // The app itself, as it is.
        Gap(40.dp)
        Screenshot("note-hero", "An experiment on a phone: what was expected, the code, and the chart its run drew")

        // The tour: one screen per part of the app.
        Gap(72.dp)
        Eyebrow("Tour")
        Text("Everything an experiment needs, in one note.", Modifier.padding(top = 8.dp), style = Type.h1, color = t.fg)
        for (s in SCREENS) {
            Gap(48.dp)
            Eyebrow(s.label)
            Text(s.title, Modifier.padding(top = 6.dp), style = Type.xl, color = t.fg)
            Text(s.text, Modifier.padding(top = 8.dp), style = Type.body, color = t.muted)
            Gap(16.dp)
            Screenshot(s.image, s.title)
        }
        Text("Screens from the app, with a sample account.", Modifier.padding(top = 24.dp), style = Type.xs, color = t.faint)

        // Four points.
        Gap(56.dp)
        for ((title, text) in POINTS) {
            Hairline()
            Text(title, Modifier.padding(top = 16.dp), style = Type.body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = t.fg)
            Text(text, Modifier.padding(top = 6.dp, bottom = 24.dp), style = Type.body, color = t.muted)
        }

        // One way to start.
        Gap(32.dp)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(t.raise).border(1.dp, t.line, RoundedCornerShape(24.dp)).padding(horizontal = 20.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Run your next experiment here.", style = Type.h1, color = t.fg, textAlign = TextAlign.Center)
            Text("Free. No card. Web and Android.", Modifier.padding(top = 8.dp), style = Type.sm, color = t.muted, textAlign = TextAlign.Center)
            Gap(24.dp)
            FilledBtn("Start free", onSignUp, Modifier.fillMaxWidth())
        }

        Row(Modifier.fillMaxWidth().padding(top = 40.dp, bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally)) {
            TextBtn("Privacy", { uri.openUri(BuildConfig.WEB_URL + "/privacy") }, style = Type.xs)
            TextBtn("Terms", { uri.openUri(BuildConfig.WEB_URL + "/terms") }, style = Type.xs)
        }
    }
}

/** One of the web's phone screenshots (assets/showcase/<name>-phone.webp), full width at its own shape, framed. */
@Composable
private fun Screenshot(name: String, description: String) {
    val context = LocalContext.current
    val bitmap = remember(name) {
        runCatching { context.assets.open("showcase/$name-phone.webp").use { BitmapFactory.decodeStream(it) } }.getOrNull()
    } ?: return
    val shape = RoundedCornerShape(24.dp)
    Image(
        bitmap.asImageBitmap(), description,
        Modifier.fillMaxWidth().aspectRatio(bitmap.width.toFloat() / bitmap.height).clip(shape).border(1.dp, t.line, shape),
        contentScale = ContentScale.FillWidth,
    )
}
