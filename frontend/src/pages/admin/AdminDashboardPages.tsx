import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Line,
  LineChart,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import {
  Activity,
  AlertTriangle,
  CalendarCheck,
  Car,
  CheckCircle2,
  Clock,
  Download,
  IndianRupee,
  Package,
  Star,
  UserCheck,
  Users,
} from 'lucide-react';
import { toast } from 'sonner';
import { api, getApiError } from '../../api/client';
import { EmptyState, PageHeader, SkeletonRows, StatCard, StatusBadge } from '../../components/ui';
import type { AdminDashboardSummary, ApiResponse, SparePart } from '../../types';
import { formatCurrency } from '../../utils/format';

const CHART_COLORS = ['#2563EB', '#10B981', '#F59E0B', '#EF4444', '#6366F1', '#0F172A', '#14B8A6'];

export function AdminOverviewPage() {
  const { data: kpi, isLoading } = useQuery({
    queryKey: ['dashboard'],
    queryFn: async () => (await api.get<ApiResponse<AdminDashboardSummary>>('/reports/dashboard')).data.data,
  });
  const { data: revenue } = useQuery({
    queryKey: ['report-revenue'],
    queryFn: async () => (await api.get<ApiResponse<any>>('/reports/revenue')).data.data,
  });
  const { data: services } = useQuery({
    queryKey: ['report-services'],
    queryFn: async () => (await api.get<ApiResponse<any>>('/reports/services')).data.data,
  });
  const { data: lowStock } = useQuery({
    queryKey: ['low-stock'],
    queryFn: async () => (await api.get<ApiResponse<SparePart[]>>('/parts/low-stock')).data.data,
  });

  if (isLoading || !kpi) return <SkeletonRows rows={5} />;

  return (
    <div>
      <PageHeader
        title="Admin Command Center"
        description="Real-time KPIs, revenue, workshop load, and low-stock alerts computed from MySQL."
      />

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard title="Total Customers" value={kpi.totalCustomers} icon={Users} accent="navy" />
        <StatCard title="Registered Vehicles" value={kpi.totalVehicles} icon={Car} accent="blue" />
        <StatCard title="Today's Appointments" value={kpi.todaysAppointments} icon={CalendarCheck} accent="blue" />
        <StatCard title="Active Service Requests" value={kpi.activeServiceRequests} icon={Activity} accent="amber" />
        <StatCard title="Completed Services" value={kpi.completedServices} icon={CheckCircle2} accent="emerald" />
        <StatCard title="Available Mechanics" value={kpi.availableMechanics} icon={UserCheck} accent="emerald" />
        <StatCard title="Monthly Revenue" value={formatCurrency(kpi.monthlyRevenue)} subtitle="Collected payments" icon={IndianRupee} accent="emerald" />
        <StatCard title="Outstanding Payments" value={formatCurrency(kpi.outstandingPayments)} icon={IndianRupee} accent="red" />
        <StatCard title="Pending Estimates" value={kpi.pendingServices} icon={Clock} accent="amber" />
        <StatCard title="Low-Stock Parts" value={kpi.lowStockParts} icon={Package} accent="red" />
        <StatCard title="Avg Rating" value={`${kpi.averageRating} / 5`} icon={Star} accent="amber" />
        <StatCard title="Avg Completion" value={`${kpi.averageCompletionHours} hrs`} icon={Clock} accent="navy" />
      </div>

      <div className="mt-6 grid gap-6 lg:grid-cols-2">
        <div className="card p-5">
          <h3 className="mb-4 text-sm font-bold text-[#0F172A]">Collected vs Invoiced Revenue</h3>
          {revenue?.series?.length > 0 ? (
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <LineChart data={revenue.series}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                  <XAxis dataKey="period" tick={{ fontSize: 11 }} />
                  <YAxis tick={{ fontSize: 11 }} />
                  <Tooltip />
                  <Legend />
                  <Line type="monotone" dataKey="collectedRevenue" name="Collected" stroke="#10B981" strokeWidth={2} />
                  <Line type="monotone" dataKey="invoicedRevenue" name="Invoiced" stroke="#2563EB" strokeWidth={2} />
                </LineChart>
              </ResponsiveContainer>
            </div>
          ) : (
            <p className="py-12 text-center text-xs text-slate-500">No revenue records in selected window.</p>
          )}
        </div>

        <div className="card p-5">
          <h3 className="mb-4 text-sm font-bold text-[#0F172A]">Service Requests by Status</h3>
          {services?.byStatus?.length > 0 ? (
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={services.byStatus.map((s: any) => ({ ...s, label: s.name.replace(/_/g, ' ') }))}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                  <XAxis dataKey="label" tick={{ fontSize: 9 }} interval={0} angle={-15} textAnchor="end" height={50} />
                  <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                  <Tooltip />
                  <Bar dataKey="count" fill="#2563EB" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          ) : (
            <p className="py-12 text-center text-xs text-slate-500">No service requests found.</p>
          )}
        </div>
      </div>

      {/* Low Stock Widget */}
      <div className="mt-6 card p-5">
        <div className="mb-3 flex items-center gap-2">
          <AlertTriangle className="h-5 w-5 text-amber-500" />
          <h3 className="text-sm font-bold text-[#0F172A]">Low-Stock & Out-of-Stock Alerts</h3>
        </div>
        {!lowStock || lowStock.length === 0 ? (
          <p className="text-xs text-emerald-700">All spare parts are above reorder thresholds.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="border-b border-slate-200 text-slate-500 uppercase">
                <tr>
                  <th className="py-2 pr-3">SKU</th>
                  <th className="py-2 pr-3">Part Name</th>
                  <th className="py-2 pr-3 text-right">Available</th>
                  <th className="py-2 pr-3 text-right">Reorder</th>
                  <th className="py-2">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {lowStock.map((p) => (
                  <tr key={p.id}>
                    <td className="py-2 pr-3 font-mono font-semibold">{p.sku}</td>
                    <td className="py-2 pr-3">{p.name}</td>
                    <td className="py-2 pr-3 text-right font-bold">{p.availableQuantity}</td>
                    <td className="py-2 pr-3 text-right">{p.reorderLevel}</td>
                    <td className="py-2">
                      <StatusBadge status={p.outOfStock ? 'OVERDUE' : 'DUE'} label={p.outOfStock ? 'Out of Stock' : 'Low Stock'} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}

export function AdminReportsPage() {
  const [from, setFrom] = useState(new Date(Date.now() - 29 * 86400000).toISOString().split('T')[0]);
  const [to, setTo] = useState(new Date().toISOString().split('T')[0]);

  const { data: revenue } = useQuery({
    queryKey: ['rep-rev', from, to],
    queryFn: async () => (await api.get<ApiResponse<any>>(`/reports/revenue?from=${from}&to=${to}`)).data.data,
  });
  const { data: services } = useQuery({
    queryKey: ['rep-srv', from, to],
    queryFn: async () => (await api.get<ApiResponse<any>>(`/reports/services?from=${from}&to=${to}`)).data.data,
  });
  const { data: mechanics } = useQuery({
    queryKey: ['rep-mec'],
    queryFn: async () => (await api.get<ApiResponse<any[]>>('/reports/mechanics')).data.data,
  });
  const { data: inventory } = useQuery({
    queryKey: ['rep-inv'],
    queryFn: async () => (await api.get<ApiResponse<any>>('/reports/inventory')).data.data,
  });
  const { data: feedback } = useQuery({
    queryKey: ['rep-fb'],
    queryFn: async () => (await api.get<ApiResponse<any>>('/reports/feedback')).data.data,
  });

  const exportCsv = async (type: string) => {
    try {
      const res = await api.get(`/reports/export?type=${type}`, { responseType: 'blob' });
      const url = URL.createObjectURL(new Blob([res.data], { type: 'text/csv' }));
      const a = document.createElement('a');
      a.href = url;
      a.download = `autocare360-${type}-report.csv`;
      a.click();
      URL.revokeObjectURL(url);
      toast.success(`Exported ${type} CSV`);
    } catch (err) {
      toast.error(getApiError(err));
    }
  };

  return (
    <div>
      <PageHeader
        title="Reports & Analytics"
        description="Interactive aggregations for revenue, services, mechanics, inventory, and ratings."
        actions={
          <div className="flex flex-wrap gap-2">
            <input type="date" className="input w-auto py-1.5 text-xs" value={from} onChange={(e) => setFrom(e.target.value)} />
            <input type="date" className="input w-auto py-1.5 text-xs" value={to} onChange={(e) => setTo(e.target.value)} />
            <button type="button" className="btn-secondary py-1.5 text-xs" onClick={() => exportCsv('services')}>
              <Download className="h-3.5 w-3.5" /> Services CSV
            </button>
            <button type="button" className="btn-secondary py-1.5 text-xs" onClick={() => exportCsv('revenue')}>
              <Download className="h-3.5 w-3.5" /> Invoices CSV
            </button>
            <button type="button" className="btn-secondary py-1.5 text-xs" onClick={() => exportCsv('inventory')}>
              <Download className="h-3.5 w-3.5" /> Inventory CSV
            </button>
          </div>
        }
      />

      <div className="mb-6 grid gap-4 sm:grid-cols-4">
        <StatCard title="Collected Revenue" value={formatCurrency(revenue?.totalCollected)} icon={IndianRupee} accent="emerald" />
        <StatCard title="Invoiced Revenue" value={formatCurrency(revenue?.totalInvoiced)} icon={IndianRupee} accent="blue" />
        <StatCard title="Stock Retail Value" value={formatCurrency(inventory?.totalValuationRetail)} icon={Package} accent="navy" />
        <StatCard title="Avg Customer Rating" value={`${feedback?.averageOverall ?? 0} / 5`} subtitle={`${feedback?.totalReviews ?? 0} reviews`} icon={Star} accent="amber" />
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <div className="card p-5">
          <h3 className="mb-3 text-sm font-bold text-[#0F172A]">Service Type Distribution</h3>
          {services?.byServiceType?.length ? (
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie data={services.byServiceType} dataKey="count" nameKey="name" outerRadius={90} label>
                    {services.byServiceType.map((_: any, i: number) => (
                      <Cell key={i} fill={CHART_COLORS[i % CHART_COLORS.length]} />
                    ))}
                  </Pie>
                  <Tooltip />
                </PieChart>
              </ResponsiveContainer>
            </div>
          ) : (
            <EmptyState icon={Activity} title="No data" description="No services in selected date range." />
          )}
        </div>

        <div className="card p-5">
          <h3 className="mb-3 text-sm font-bold text-[#0F172A]">Mechanic Workload & Productivity</h3>
          {mechanics?.length ? (
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={mechanics}>
                  <CartesianGrid strokeDasharray="3 3" />
                  <XAxis dataKey="mechanicName" tick={{ fontSize: 10 }} />
                  <YAxis allowDecimals={false} />
                  <Tooltip />
                  <Legend />
                  <Bar dataKey="activeJobs" name="Active" fill="#F59E0B" />
                  <Bar dataKey="completedJobs" name="Completed" fill="#10B981" />
                </BarChart>
              </ResponsiveContainer>
            </div>
          ) : (
            <p className="py-12 text-center text-xs text-slate-500">No mechanic metrics yet.</p>
          )}
        </div>

        <div className="card p-5">
          <h3 className="mb-3 text-sm font-bold text-[#0F172A]">Most Consumed Spare Parts</h3>
          {inventory?.topConsumed?.length ? (
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={inventory.topConsumed} layout="vertical">
                  <CartesianGrid strokeDasharray="3 3" />
                  <XAxis type="number" allowDecimals={false} />
                  <YAxis type="category" dataKey="sku" width={90} tick={{ fontSize: 10 }} />
                  <Tooltip />
                  <Bar dataKey="consumedQuantity" name="Units Used" fill="#2563EB" />
                </BarChart>
              </ResponsiveContainer>
            </div>
          ) : (
            <p className="py-12 text-center text-xs text-slate-500">No consumed parts recorded yet.</p>
          )}
        </div>

        <div className="card p-5">
          <h3 className="mb-3 text-sm font-bold text-[#0F172A]">Customer Rating Distribution</h3>
          {feedback?.ratingDistribution?.length ? (
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={feedback.ratingDistribution}>
                  <CartesianGrid strokeDasharray="3 3" />
                  <XAxis dataKey="name" />
                  <YAxis allowDecimals={false} />
                  <Tooltip />
                  <Bar dataKey="count" name="Reviews" fill="#F59E0B" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          ) : (
            <p className="py-12 text-center text-xs text-slate-500">No ratings submitted yet.</p>
          )}
        </div>
      </div>
    </div>
  );
}

export function AdminSettingsPage() {
  const qc = useQueryClient();
  const { data, isLoading } = useQuery({
    queryKey: ['admin-settings'],
    queryFn: async () => (await api.get<ApiResponse<{ key: string; value: string; description: string }[]>>('/admin/settings')).data.data,
  });

  const saveMut = useMutation({
    mutationFn: ({ key, value }: { key: string; value: string }) => api.put(`/admin/settings/${key}`, { value }),
    onSuccess: () => {
      toast.success('Setting saved');
      qc.invalidateQueries({ queryKey: ['admin-settings'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const runReminders = useMutation({
    mutationFn: () => api.post<ApiResponse<{ notificationsSent: number }>>('/reminders/process-scheduled'),
    onSuccess: (res) => toast.success(`Reminder scan complete. Sent ${res.data.data.notificationsSent} notification(s).`),
    onError: (err) => toast.error(getApiError(err)),
  });

  if (isLoading) return <SkeletonRows rows={4} />;

  return (
    <div>
      <PageHeader
        title="System Settings"
        description="Configure operating hours, slot capacity, billing defaults, and scheduled reminders."
        actions={
          <button type="button" className="btn-primary" onClick={() => runReminders.mutate()} disabled={runReminders.isPending}>
            Run Reminder Scan Now
          </button>
        }
      />
      <div className="card divide-y divide-slate-100">
        {data?.map((s) => (
          <SettingRow key={s.key} setting={s} onSave={(value) => saveMut.mutate({ key: s.key, value })} />
        ))}
      </div>
    </div>
  );
}

function SettingRow({
  setting,
  onSave,
}: {
  setting: { key: string; value: string; description: string };
  onSave: (val: string) => void;
}) {
  const [val, setVal] = useState(setting.value);
  return (
    <div className="flex flex-col gap-3 p-4 sm:flex-row sm:items-center sm:justify-between">
      <div>
        <p className="font-mono text-xs font-bold text-[#0F172A]">{setting.key}</p>
        <p className="text-xs text-slate-500">{setting.description}</p>
      </div>
      <div className="flex items-center gap-2">
        <input className="input w-56" value={val} onChange={(e) => setVal(e.target.value)} />
        <button type="button" className="btn-secondary text-xs py-2" onClick={() => onSave(val)}>
          Save
        </button>
      </div>
    </div>
  );
}
