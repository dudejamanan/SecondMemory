package com.manan.secondmemory.assistant

sealed class AssistantState {

    data object Starting : AssistantState()

    data object LoadingAI : AssistantState()

    data object Ready : AssistantState()

    data object Listening : AssistantState()

    data object ProcessingMemory : AssistantState()

    data object SearchingMemory : AssistantState()

    data object Speaking : AssistantState()

    data class Error(
        val message: String
    ) : AssistantState()
}