package com.dnfapps.arrmatey.downloadclient.api.model

enum class NzbgetEditQueueAction(val value: String) {
    GroupPause("GroupPause"),
    GroupResume("GroupResume"),
    GroupDelete("GroupDelete"),
    GroupParkDelete("GroupParkDelete"),
    GroupMoveTop("GroupMoveTop"),
    GroupMoveBottom("GroupMoveBottom"),
    GroupMoveOffset("GroupMoveOffset"),
}
