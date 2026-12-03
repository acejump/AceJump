import com.intellij.openapi.actionSystem.ActionPlaces
import com.intellij.openapi.actionSystem.ActionUiKind
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.DataContext
import com.intellij.openapi.actionSystem.impl.SimpleDataContext
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.editor.actionSystem.TypedAction
import com.intellij.openapi.fileEditor.TextEditor
import com.intellij.testFramework.FileEditorManagerTestCase
import org.acejump.action.AceAction
import org.acejump.config.AceConfig
import org.acejump.session.SessionManager

class SearchNotificationTest : FileEditorManagerTestCase() {
  fun testTypedSearchWithNoSelectedTextEditor() = withStandaloneEditor { editor ->
    perform(AceAction.ActivateOrCycleMode(), editor)
    TypedAction.getInstance().actionPerformed(editor, 'w', context(editor))

    assertEquals(2, editor.markupModel.allHighlighters.size)
  }

  fun testRegexSearchWithNoSelectedTextEditor() = withStandaloneEditor { editor ->
    perform(AceAction.StartAllWordsMode(), editor)

    assertEquals(2, SessionManager[editor]!!.tags.size)
  }

  fun testEmptyExternalResultsWithSearchHintEnabled() = withStandaloneEditor { editor ->
    val session = SessionManager.start(editor)
    session.markResults(emptyMap())

    assertTrue(session.tags.isEmpty())
  }

  private fun withStandaloneEditor(test: (Editor) -> Unit) {
    assertFalse(manager!!.splitters.getSelectedEditors().any { it is TextEditor })

    val factory = EditorFactory.getInstance()
    val editor = factory.createEditor(factory.createDocument("word word"), project)
    val settings = AceConfig.settings
    val previousShowHint = settings.showSearchNotification
    val previousSearchWholeFile = settings.searchWholeFile
    try {
      settings.showSearchNotification = true
      settings.searchWholeFile = true
      test(editor)
    } finally {
      settings.showSearchNotification = previousShowHint
      settings.searchWholeFile = previousSearchWholeFile
      SessionManager.end(editor, null)
      factory.releaseEditor(editor)
    }
  }

  private fun context(editor: Editor): DataContext = SimpleDataContext.builder()
    .add(CommonDataKeys.EDITOR, editor)
    .add(CommonDataKeys.PROJECT, project)
    .build()

  private fun perform(action: AceAction, editor: Editor) {
    val event = AnActionEvent.createEvent(action, context(editor), null, ActionPlaces.UNKNOWN, ActionUiKind.NONE, null)
    action.actionPerformed(event)
  }
}
