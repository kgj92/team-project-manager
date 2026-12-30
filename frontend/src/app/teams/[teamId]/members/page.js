import MemberList from "@/features/teams/components/MemberList";

export default async function MembersPage({ params }) {
  const { teamId } = await params;
  return <MemberList teamId={teamId} />;
}
