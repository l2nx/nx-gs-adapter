/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import io.netty.buffer.ByteBuf;

/** Writes its opcode and body; the frame header in front of it is the caller's. */
public sealed interface GameServerPacket
        permits SAbnormalStatusUpdate,
                SActionFail,
                SAttack,
                SCharacterSelected,
                SCharacterSelectionInfo,
                SChooseInventoryItem,
                SDie,
                SEnchantResult,
                SExApplyVariationOption,
                SExAttributeEnchantResult,
                SExAutoSoulshot,
                SExBuySellList,
                SExChangePostState,
                SExCharInfo,
                SExChooseInventoryAttributeItem,
                SExPutEnchantSupportItemResult,
                SExPutEnchantTargetItemResult,
                SExReplyReceivedPost,
                SExReplyWritePost,
                SExShowSentPostList,
                SExUserBookmark,
                SExItemScore,
                SExUserInfoInvenweight,
                SExVariationResult,
                SInventoryUpdate,
                SItemlist,
                SVersionCheck,
                SLogoutOk,
                SMagicSkillCanceled,
                SMagicSkillLaunched,
                SMagicSkillUse,
                SMoveToLocation,
                SMultiSellList,
                SNetPing,
                SNpcHtmlMessage,
                SNpcInfo,
                SPledgeInfo,
                SRevive,
                SServerClose,
                SServerCloseSocket,
                SShowBoard,
                SStatusUpdate,
                SStopMove,
                SSystemMsg,
                STeleportToLocation,
                SUserInfo,
                SValidateLocation {
    void write(ByteBuf out);
}
