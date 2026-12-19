/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import io.netty.buffer.ByteBuf;

/** Encodes its opcode and body; the frame header in front of it is the caller's. */
public sealed interface GameClientPacket
        permits CAppearing,
                CLogin,
                CCharacterSelect,
                CEnterWorld,
                CExApplyVariationOption,
                CExAutoplaySetting,
                CExBrVipProductListReq,
                CExChooseInventoryAttributeItem,
                CExRequestClassChangeVerifying,
                CExSelectedQuestZoneid,
                CExTryToPutEnchantSupportItem,
                CExTryToPutEnchantTargetItem,
                CExUnnamed2F5,
                CExUnnamed312,
                CExUnnamed319,
                CExUnnamed329,
                CExUnnamed32D,
                CExUnnamed32F,
                CExUnnamed331,
                CExUnnamed333,
                CExUnnamed335,
                CExUnnamed337,
                CExUnnamed348,
                CGameguardReply,
                CLogout,
                CNetPing,
                CVersion,
                CExAdenlabBossInfo,
                CExAdenlabTranscendProb,
                CExAutoSoulshot,
                CExBrVersion,
                CExCraftSlotProbList,
                CExTeleportUi,
                CExUserHardwareInfo,
                CExLoadUiSetting,
                CExReqManorList,
                CPledgeCrest,
                CPledgeInfo,
                CExPostItemFee,
                CExCancelSendPost,
                CExDeleteReceivedPost,
                CExDeleteSentPost,
                CExReceivePost,
                CExRejectPost,
                CExRequestReceivedPost,
                CExRequestSentPostList,
                CExSendPost,
                CRestartPoint,
                CRequestEnchantItem,
                CRequestRefine,
                CRequestSkillCoolTime,
                CTargetUnselected,
                CUseItem,
                CExUserBanInfo,
                CExUserBookmark,
                CExRequestLuckyGameInfo,
                CValidatePosition {
    void encode(ByteBuf out);
}
