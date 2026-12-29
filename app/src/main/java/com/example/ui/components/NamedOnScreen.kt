package com.example.ui.components

import android.view.View
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull

/**
 * Everything with a name that is on the screen right now: what can be pressed, headings, and pictures and decorations
 * that have been given one. Read from what the app already tells a screen reader, so nothing is listed here.
 *
 * What a person types, passwords and running text are left alone, and so is the twin's own swarm, which would otherwise
 * pick up the words it had just made.
 */
fun namedOnScreen(view: View): List<String> {
    val root = (view as? RootForTest)?.semanticsOwner?.rootSemanticsNode ?: return emptyList()
    val names = LinkedHashSet<String>()
    fun look(node: SemanticsNode) {
        val c = node.config
        if (c.getOrNull(SemanticsProperties.TestTag) == "twin_swarm_panel") return
        if (SemanticsProperties.Password in c || SemanticsProperties.EditableText in c || SemanticsActions.SetText in c) return
        if (!node.boundsInWindow.isEmpty) {
            val given = c.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()
            val shown = c.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text
                ?.takeIf { SemanticsActions.OnClick in c || SemanticsProperties.Heading in c }
            (given ?: shown)?.trim()?.takeIf { isAName(it) }?.let(names::add)
        }
        node.children.forEach(::look)
    }
    look(root)
    return names.toList()
}

/** CLOSEST: a name has letters in it and is no longer than five words. Anything longer is something being said. */
internal fun isAName(text: String): Boolean = text.any { it.lowercaseChar() in 'a'..'z' } && text.split(Regex("\\s+")).size <= 5
