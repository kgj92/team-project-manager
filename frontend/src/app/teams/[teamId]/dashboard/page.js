import Dashboard from "@/features/dashboard/components/Dashboard";

export default async function DashboardPage({ params }) {
  const { teamId } = await params;
  return <Dashboard teamId={teamId} />;
}
