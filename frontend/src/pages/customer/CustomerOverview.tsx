import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import {
  Activity,
  BellRing,
  CalendarCheck,
  Car,
  CheckCircle2,
  FileText,
  Plus,
  ArrowRight,
} from 'lucide-react';
import { api } from '../../api/client';
import { EmptyState, PageHeader, SkeletonRows, StatCard, StatusBadge } from '../../components/ui';
import type { ApiResponse, CustomerDashboardSummary } from '../../types';
import { formatCurrency, formatDateTime } from '../../utils/format';

export function CustomerOverview() {
  const { data, isLoading } = useQuery({
    queryKey: ['customer-dashboard'],
    queryFn: async () => {
      const res = await api.get<ApiResponse<CustomerDashboardSummary>>('/reports/customer-dashboard');
      return res.data.data;
    },
  });

  return (
    <div>
      <PageHeader
        title="Customer Overview"
        description="Live summary of your vehicles, active service requests, invoices, and maintenance reminders."
        actions={
          <>
            <Link to="/customer/vehicles" className="btn-secondary">
              <Plus className="h-4 w-4" /> Add Vehicle
            </Link>
            <Link to="/customer/book" className="btn-primary">
              <CalendarCheck className="h-4 w-4" /> Book Service
            </Link>
          </>
        }
      />

      {isLoading || !data ? (
        <SkeletonRows rows={4} />
      ) : (
        <>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            <StatCard title="Registered Vehicles" value={data.totalVehicles} icon={Car} accent="navy" />
            <StatCard title="Upcoming Appointments" value={data.upcomingAppointments} icon={CalendarCheck} accent="blue" />
            <StatCard title="Active Service Requests" value={data.activeServiceRequests} icon={Activity} accent="amber" />
            <StatCard title="Completed Services" value={data.completedServices} icon={CheckCircle2} accent="emerald" />
            <StatCard title="Pending Invoices" value={data.pendingInvoices} icon={FileText} accent="red" />
            <StatCard title="Maintenance Reminders" value={data.upcomingReminders} icon={BellRing} accent="blue" />
          </div>

          <div className="mt-8">
            <div className="mb-3 flex items-center justify-between">
              <h2 className="text-base font-bold text-[#0F172A]">Recent Service Activities</h2>
              <Link to="/customer/track" className="text-xs font-semibold text-[#2563EB] hover:underline">
                View All →
              </Link>
            </div>
            {data.recentActivities.length === 0 ? (
              <EmptyState
                icon={Activity}
                title="No service records yet"
                description="Book your first service appointment to track vehicle care in real time."
                action={
                  <Link to="/customer/book" className="btn-primary">
                    Book a Service
                  </Link>
                }
              />
            ) : (
              <div className="card overflow-x-auto">
                <table className="w-full text-left text-sm">
                  <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold uppercase text-slate-500">
                    <tr>
                      <th className="px-4 py-3">Request #</th>
                      <th className="px-4 py-3">Vehicle</th>
                      <th className="px-4 py-3">Service</th>
                      <th className="px-4 py-3">Status</th>
                      <th className="px-4 py-3">Estimate</th>
                      <th className="px-4 py-3">Updated</th>
                      <th className="px-4 py-3 text-right">Action</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {data.recentActivities.map((sr) => (
                      <tr key={sr.id} className="hover:bg-slate-50">
                        <td className="px-4 py-3 font-mono text-xs font-semibold text-[#0F172A]">{sr.requestNumber}</td>
                        <td className="px-4 py-3">
                          <div className="font-medium text-[#0F172A]">{sr.vehicleLabel}</div>
                          <div className="text-xs text-slate-500">{sr.vehicleRegistration}</div>
                        </td>
                        <td className="px-4 py-3 text-slate-700">{sr.serviceTypeName}</td>
                        <td className="px-4 py-3"><StatusBadge status={sr.status} /></td>
                        <td className="px-4 py-3 font-medium">{formatCurrency(sr.estimatedTotalCost)}</td>
                        <td className="px-4 py-3 text-xs text-slate-500">{formatDateTime(sr.updatedAt)}</td>
                        <td className="px-4 py-3 text-right">
                          <Link
                            to={`/customer/track/${sr.id}`}
                            className="inline-flex items-center gap-1 text-xs font-semibold text-[#2563EB] hover:underline"
                          >
                            Track <ArrowRight className="h-3 w-3" />
                          </Link>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </>
      )}
    </div>
  );
}
