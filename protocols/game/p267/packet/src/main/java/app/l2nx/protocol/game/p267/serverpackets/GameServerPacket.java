/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.serverpackets;

import io.netty.buffer.ByteBuf;

/** Writes its opcode and body; the frame header in front of it is the caller's. */
public sealed interface GameServerPacket
        permits SActionFail,
                SAttack,
                SCharacterCreateFail,
                SCharacterCreateSuccess,
                SCharacterDeleteFail,
                SCharacterDeleteSuccess,
                SCharacterSelected,
                SCharacterSelectionInfo,
                SSay2,
                SDeleteObject,
                SDie,
                SExChangePostState,
                SExNoticePostArrived,
                SExReplyWritePost,
                SExReplyPostItemList,
                SExReplyReceivedPost,
                SExReplySentPost,
                SExShowReceivedPostList,
                SExShowSentPostList,
                SVersionCheck,
                SLogoutOk,
                SLoginResult,
                SMagicSkillUse,
                SMoveToLocation,
                SMoveToPawn,
                SMyTargetSelected,
                SRestartResponse,
                SRevive,
                SServerClose,
                SStatusUpdate,
                SStopMove,
                SSystemMsg,
                STeleportToLocation,
                SValidateLocation {
    void write(ByteBuf out);
}
