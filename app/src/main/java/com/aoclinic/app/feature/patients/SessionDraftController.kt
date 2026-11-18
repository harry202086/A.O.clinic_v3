package com.aoclinic.app.feature.patients

import com.aoclinic.app.domain.model.Session
import com.aoclinic.app.domain.model.workspace.WorkspaceState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SessionDraft(
    val note: String = "",
    val complications: Set<String> = emptySet(),
    val workspace: Map<String, Any> = emptyMap(),
    val dirty: Boolean = false,
    val lastSentFingerprint: String? = null
)

class SessionDraftController(
    private val scope: CoroutineScope,
    private val onSaveDraft: (sessionId: String, note: String, complications: Set<String>, workspace: Map<String, Any>) -> Unit
) {
    private val _drafts = MutableStateFlow<Map<String, SessionDraft>>(emptyMap())
    val drafts: StateFlow<Map<String, SessionDraft>> = _drafts.asStateFlow()

    private val workspaceStates = mutableMapOf<String, WorkspaceState>()
    private val debounceJobs = mutableMapOf<String, Job>()

    fun getDraft(sessionId: String): SessionDraft? = _drafts.value[sessionId]

    fun getOrCreateWorkspaceState(sessionId: String, initialData: Map<String, Any>): WorkspaceState {
        return workspaceStates.getOrPut(sessionId) {
            val draft = _drafts.value[sessionId]
            WorkspaceState(draft?.workspace ?: initialData)
        }
    }

    private fun calculateFingerprint(
        note: String,
        complications: Set<String>,
        workspace: Map<String, Any>
    ): String {
        val sortedComplications = complications.sorted().joinToString(",")
        val sortedWorkspace = workspace.entries.sortedBy { it.key }.joinToString(";") { "${it.key}=${it.value}" }
        return "note=$note|comp=$sortedComplications|ws=$sortedWorkspace"
    }

    fun onSessionSnapshots(sessions: List<Session>) {
        val currentMap = _drafts.value.toMutableMap()
        var changed = false

        for (session in sessions) {
            val snapshotNote = session.note ?: ""
            val snapshotComp = session.complications.toSet()
            val snapshotWs = session.data
            val snapshotFp = calculateFingerprint(snapshotNote, snapshotComp, snapshotWs)

            val existingDraft = currentMap[session.id]

            if (existingDraft == null || !existingDraft.dirty) {
                currentMap[session.id] = SessionDraft(
                    note = snapshotNote,
                    complications = snapshotComp,
                    workspace = snapshotWs,
                    dirty = false,
                    lastSentFingerprint = snapshotFp
                )
                workspaceStates[session.id]?.resetFromMap(snapshotWs)
                changed = true
            } else {
                if (snapshotFp == existingDraft.lastSentFingerprint) {
                    // Echo of our own write: keep local draft
                } else {
                    // External snapshot change while dirty: keep local draft
                }
            }
        }

        if (changed) {
            _drafts.value = currentMap
        }
    }

    fun edit(
        session: Session,
        note: String? = null,
        complications: Set<String>? = null,
        workspace: Map<String, Any>? = null
    ) {
        val sessionId = session.id
        val currentDraft = _drafts.value[sessionId] ?: SessionDraft(
            note = session.note ?: "",
            complications = session.complications.toSet(),
            workspace = session.data,
            dirty = false,
            lastSentFingerprint = null
        )

        val newNote = note ?: currentDraft.note
        val newComplications = complications ?: currentDraft.complications
        val newWorkspace = workspace ?: currentDraft.workspace

        val updatedDraft = currentDraft.copy(
            note = newNote,
            complications = newComplications,
            workspace = newWorkspace,
            dirty = true
        )

        _drafts.value = _drafts.value + (sessionId to updatedDraft)

        debounceJobs[sessionId]?.cancel()
        debounceJobs[sessionId] = scope.launch {
            delay(800)
            flush(sessionId)
        }
    }

    fun flush(sessionId: String) {
        debounceJobs[sessionId]?.cancel()
        debounceJobs.remove(sessionId)

        val draft = _drafts.value[sessionId] ?: return
        if (!draft.dirty) return

        val fingerprint = calculateFingerprint(draft.note, draft.complications, draft.workspace)
        _drafts.value = _drafts.value + (sessionId to draft.copy(dirty = false, lastSentFingerprint = fingerprint))

        onSaveDraft(sessionId, draft.note, draft.complications, draft.workspace)
    }

    fun flush(session: Session) {
        flush(session.id)
    }

    fun flushAll(sessions: List<Session>) {
        sessions.forEach { flush(it.id) }
    }
}
