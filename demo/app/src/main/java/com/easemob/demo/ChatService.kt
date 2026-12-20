package com.easemob.demo

import com.hyphenate.EMCallBack
import com.hyphenate.chat.EMClient
import com.hyphenate.chat.EMMessage
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class ChatType(val sdkType: EMMessage.ChatType) {
    Single(EMMessage.ChatType.Chat),
    Group(EMMessage.ChatType.GroupChat),
}

class ChatServiceException(val code: Int, message: String?) : Exception(message)

object ChatService {

    suspend fun login(userId: String, token: String) = awaitCallback { callback ->
        EMClient.getInstance().loginWithToken(userId, token, callback)
    }

    suspend fun logout() = awaitCallback { callback ->
        EMClient.getInstance().logout(true, callback)
    }

    suspend fun sendText(content: String, to: String, chatType: ChatType): EMMessage {
        val message = EMMessage.createTextSendMessage(content, to).apply {
            this.chatType = chatType.sdkType
        }
        awaitCallback { callback ->
            message.setMessageStatusCallback(callback)
            EMClient.getInstance().chatManager().sendMessage(message)
        }
        return message
    }

    private suspend fun awaitCallback(block: (EMCallBack) -> Unit) =
        suspendCancellableCoroutine { continuation ->
            block(object : EMCallBack {
                override fun onSuccess() {
                    if (continuation.isActive) continuation.resume(Unit)
                }

                override fun onError(code: Int, error: String?) {
                    if (continuation.isActive) continuation.resumeWithException(ChatServiceException(code, error))
                }
            })
        }
}
