import ResetForm from "@/features/auth/components/ResetForm";

// 주소에 재설정 토큰이 있으므로 다른 곳으로 Referer를 보내지 않는다.
export const metadata = { referrer: "no-referrer" };

export default async function ResetPage({ searchParams }) {
  const { token } = await searchParams;
  return <ResetForm token={typeof token === "string" ? token : ""} />;
}
