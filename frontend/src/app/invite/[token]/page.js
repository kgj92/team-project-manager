import InviteEntry from "@/features/teams/components/InviteEntry";

// 주소에 초대 토큰이 있으므로 다른 곳으로 Referer를 보내지 않는다.
export const metadata = { referrer: "no-referrer" };

export default async function InvitePage({ params }) {
  const { token } = await params;
  return <InviteEntry token={token} />;
}
