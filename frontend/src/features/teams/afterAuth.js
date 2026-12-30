import { clearPendingInvite, getPendingInvite, setFlash } from "@/lib/invite";
import { joinByInvite } from "./api";

// 가입·로그인 뒤 이동한다. 초대 링크를 거쳐 왔으면 바로 참여하고 그 팀 보드로 간다.
export async function goAfterAuth(router) {
  const inviteToken = getPendingInvite();
  if (!inviteToken) {
    router.replace("/teams");
    return;
  }
  try {
    const result = await joinByInvite(inviteToken);
    clearPendingInvite();
    router.replace(`/teams/${result.teamId}/board`);
  } catch (error) {
    // 참여하지 못해도 로그인은 끝났으므로 내 팀 목록에서 알린다.
    if (!error.unknownResult && error.code !== "UNAUTHENTICATED") clearPendingInvite();
    setFlash({ notice: error.message });
    router.replace("/teams");
  }
}
