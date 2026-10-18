package com.tay.taysecurity.android.model

data class SmsMessageModel(
    val id: String = "",
    val threadId: String = "",
    val address: String = "",
    val body: String = "",
    val date: Long = 0L,
    val isRead: Boolean = true,
    val type: Int = 1 // 1 = Inbox, 2 = Sent
)

data class SmsThreadModel(
    val threadId: String = "",
    val address: String = "",
    val contactName: String = "",
    val lastMessage: String = "",
    val date: Long = 0L,
    val unreadCount: Int = 0,
    val isContact: Boolean = false
)
