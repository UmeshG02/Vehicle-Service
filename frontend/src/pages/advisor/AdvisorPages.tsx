import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Activity,
  CalendarCheck,
  CheckCircle2,
  ClipboardCheck,
  ClipboardList,
  IndianRupee,
  Loader2,
  Package,
  QrCode,
  Search,
  UserCheck,
  XCircle,
  Plus,
} from 'lucide-react';
import { toast } from 'sonner';
import { api, getApiError } from '../../api/client';
import { EmptyState, Modal, PageHeader, SkeletonRows, StatCard, StatusBadge } from '../../components/ui';
import type {
  AdminDashboardSummary,
  ApiResponse,
  Appointment,
  EstimateItem,
  JobCard,
  Mechanic,
  PageResponse,
  ServiceRequest,
  User,
} from '../../types';
import { formatCurrency, formatDate, humanizeEnum } from '../../utils/format';

export function AdvisorOverview() {
  const { data, isLoading } = useQuery({
    queryKey: ['dashboard'],
    queryFn: async () => {
      const res = await api.get<ApiResponse<AdminDashboardSummary>>('/reports/dashboard');
      return res.data.data;
    },
  });

  return (
    <div>
      <PageHeader title="Service Advisor Desk" description="Today's workshop queue, pending approvals, and active repairs." />
      {isLoading || !data ? (
        <SkeletonRows rows={3} />
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <StatCard title="Today's Appointments" value={data.todaysAppointments} icon={CalendarCheck} accent="blue" />
          <StatCard title="Active Service Requests" value={data.activeServiceRequests} icon={Activity} accent="amber" />
          <StatCard title="Pending Approvals" value={data.pendingServices} icon={ClipboardList} accent="navy" />
          <StatCard title="Available Mechanics" value={data.availableMechanics} icon={UserCheck} accent="emerald" />
          <StatCard title="Completed Services" value={data.completedServices} icon={CheckCircle2} accent="emerald" />
          <StatCard title="Outstanding Balance" value={formatCurrency(data.outstandingPayments)} icon={IndianRupee} accent="red" />
          <StatCard title="Low-Stock Parts" value={data.lowStockParts} icon={Package} accent="amber" />
          <StatCard title="Total Vehicles" value={data.totalVehicles} icon={ClipboardCheck} accent="navy" />
        </div>
      )}
    </div>
  );
}

export function AdvisorAppointmentsPage() {
  const qc = useQueryClient();
  const [statusFilter, setStatusFilter] = useState('');
  const [checkInTarget, setCheckInTarget] = useState<Appointment | null>(null);
  const [mileage, setMileage] = useState(0);
  const [condition, setCondition] = useState('Exterior checked; normal condition.');
  const [rejectTarget, setRejectTarget] = useState<Appointment | null>(null);
  const [rejectReason, setRejectReason] = useState('');

  const { data, isLoading } = useQuery({
    queryKey: ['advisor-appointments', statusFilter],
    queryFn: async () => {
      const qs = new URLSearchParams({ size: '50' });
      if (statusFilter) qs.set('status', statusFilter);
      const res = await api.get<ApiResponse<PageResponse<Appointment>>>(`/appointments?${qs.toString()}`);
      return res.data.data.content;
    },
  });

  const confirmMut = useMutation({
    mutationFn: (id: number) => api.patch(`/appointments/${id}/confirm`, { remarks: 'Confirmed by advisor' }),
    onSuccess: () => {
      toast.success('Appointment confirmed');
      qc.invalidateQueries({ queryKey: ['advisor-appointments'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const rejectMut = useMutation({
    mutationFn: () => api.patch(`/appointments/${rejectTarget!.id}/reject`, { remarks: rejectReason }),
    onSuccess: () => {
      toast.success('Appointment rejected');
      setRejectTarget(null);
      setRejectReason('');
      qc.invalidateQueries({ queryKey: ['advisor-appointments'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const checkInMut = useMutation({
    mutationFn: async () => {
      await api.patch(`/appointments/${checkInTarget!.id}/check-in`, {
        currentMileage: mileage,
        vehicleCondition: condition,
        remarks: 'Checked in at reception bay',
      });
      await api.post('/service-requests', {
        appointmentId: checkInTarget!.id,
        currentMileage: mileage,
        priority: 'NORMAL',
        customerComplaints: checkInTarget!.issueDescription,
      });
    },
    onSuccess: () => {
      toast.success('Vehicle checked in & Service Request created!');
      setCheckInTarget(null);
      qc.invalidateQueries({ queryKey: ['advisor-appointments'] });
      qc.invalidateQueries({ queryKey: ['service-requests'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const openSrMut = useMutation({
    mutationFn: (a: Appointment) =>
      api.post('/service-requests', {
        appointmentId: a.id,
        currentMileage: a.checkInMileage ?? undefined,
        priority: 'NORMAL',
        customerComplaints: a.issueDescription,
      }),
    onSuccess: () => {
      toast.success('Service Request created!');
      qc.invalidateQueries({ queryKey: ['advisor-appointments'] });
      qc.invalidateQueries({ queryKey: ['service-requests'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  return (
    <div>
      <PageHeader title="Appointment Management & Check-In" description="Confirm, reject, and check in vehicles to launch service requests." />

      <div className="mb-4 flex flex-wrap gap-2">
        {['', 'PENDING', 'CONFIRMED', 'CHECKED_IN', 'REJECTED', 'CANCELLED'].map((st) => (
          <button
            key={st || 'ALL'}
            type="button"
            onClick={() => setStatusFilter(st)}
            className={`rounded-full px-3 py-1 text-xs font-semibold border transition ${
              statusFilter === st ? 'border-[#2563EB] bg-[#2563EB] text-white' : 'border-slate-200 bg-white text-slate-600'
            }`}
          >
            {st ? st.replace('_', ' ') : 'All'}
          </button>
        ))}
      </div>

      {isLoading ? (
        <SkeletonRows rows={4} />
      ) : !data || data.length === 0 ? (
        <EmptyState icon={CalendarCheck} title="No appointments found" description="Incoming customer bookings appear here." />
      ) : (
        <div className="card overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">Ref</th>
                <th className="px-4 py-3">Customer / Vehicle</th>
                <th className="px-4 py-3">Service</th>
                <th className="px-4 py-3">Date & Slot</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {data.map((a) => (
                <tr key={a.id} className="hover:bg-slate-50">
                  <td className="px-4 py-3 font-mono text-xs font-semibold">{a.bookingReference}</td>
                  <td className="px-4 py-3">
                    <div className="font-semibold text-[#0F172A]">{a.customerName}</div>
                    <div className="text-xs text-slate-500">{a.vehicleLabel} · {a.vehicleRegistration}</div>
                  </td>
                  <td className="px-4 py-3">{a.serviceTypeName}</td>
                  <td className="px-4 py-3 text-xs">{formatDate(a.appointmentDate)} · {a.startTime.slice(0, 5)}</td>
                  <td className="px-4 py-3"><StatusBadge status={a.status} /></td>
                  <td className="px-4 py-3 text-right space-x-1.5 whitespace-nowrap">
                    {a.status === 'PENDING' && (
                      <>
                        <button type="button" className="btn-primary py-1 px-2.5 text-xs" onClick={() => confirmMut.mutate(a.id)}>
                          Confirm
                        </button>
                        <button
                          type="button"
                          className="btn-secondary py-1 px-2.5 text-xs text-red-600"
                          onClick={() => setRejectTarget(a)}
                        >
                          Reject
                        </button>
                      </>
                    )}
                    {a.status === 'CONFIRMED' && (
                      <button
                        type="button"
                        className="btn-primary py-1 px-2.5 text-xs bg-emerald-600 hover:bg-emerald-700"
                        onClick={() => {
                          setCheckInTarget(a);
                          setMileage(a.checkInMileage || 0);
                        }}
                      >
                        Check In & Open SR
                      </button>
                    )}
                    {a.status === 'CHECKED_IN' && !a.serviceRequestId && (
                      <button
                        type="button"
                        className="btn-primary py-1 px-2.5 text-xs"
                        disabled={openSrMut.isPending}
                        onClick={() => openSrMut.mutate(a)}
                      >
                        Open Service Request
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <Modal open={!!checkInTarget} onClose={() => setCheckInTarget(null)} title={`Check In — ${checkInTarget?.vehicleRegistration ?? ''}`}>
        <div className="space-y-4">
          <div>
            <label className="label">Current Odometer Reading (km)</label>
            <input type="number" className="input" value={mileage} onChange={(e) => setMileage(Number(e.target.value))} />
          </div>
          <div>
            <label className="label">Vehicle Condition Notes</label>
            <textarea rows={3} className="input" value={condition} onChange={(e) => setCondition(e.target.value)} />
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" className="btn-secondary" onClick={() => setCheckInTarget(null)}>Cancel</button>
            <button type="button" className="btn-primary" disabled={checkInMut.isPending} onClick={() => checkInMut.mutate()}>
              {checkInMut.isPending && <Loader2 className="h-4 w-4 animate-spin" />}
              Confirm Check-In
            </button>
          </div>
        </div>
      </Modal>

      <Modal open={!!rejectTarget} onClose={() => setRejectTarget(null)} title={`Reject ${rejectTarget?.bookingReference ?? ''}`}>
        <div className="space-y-4">
          <div>
            <label className="label">Rejection Reason</label>
            <textarea rows={3} className="input" placeholder="Explain why this slot cannot be accepted..." value={rejectReason} onChange={(e) => setRejectReason(e.target.value)} />
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" className="btn-secondary" onClick={() => setRejectTarget(null)}>Cancel</button>
            <button type="button" className="btn-danger" disabled={rejectMut.isPending} onClick={() => rejectMut.mutate()}>
              Reject Booking
            </button>
          </div>
        </div>
      </Modal>
    </div>
  );
}

export function AdvisorServiceRequestsPage() {
  const qc = useQueryClient();
  const [search, setSearch] = useState('');
  const [estimateTarget, setEstimateTarget] = useState<ServiceRequest | null>(null);
  const [assignTarget, setAssignTarget] = useState<ServiceRequest | null>(null);
  const [jcTarget, setJcTarget] = useState<ServiceRequest | null>(null);
  const [qcTarget, setQcTarget] = useState<ServiceRequest | null>(null);
  const [invoiceTarget, setInvoiceTarget] = useState<ServiceRequest | null>(null);

  const [estItems, setEstItems] = useState<EstimateItem[]>([
    { itemType: 'LABOR', description: 'Service Labor', quantity: 1, unitPrice: 1500, taxRate: 18 },
  ]);
  const [estDiscount, setEstDiscount] = useState(0);
  const [estNotes, setEstNotes] = useState('');
  const [qcNotes, setQcNotes] = useState('');
  const [invDiscount, setInvDiscount] = useState(0);
  const [invAdd, setInvAdd] = useState(0);
  const [jcRepairs, setJcRepairs] = useState('');
  const [jcParts, setJcParts] = useState('');

  const { data, isLoading } = useQuery({
    queryKey: ['service-requests', search],
    queryFn: async () => {
      const qs = new URLSearchParams({ size: '50' });
      if (search) qs.set('search', search);
      const res = await api.get<ApiResponse<PageResponse<ServiceRequest>>>(`/service-requests?${qs.toString()}`);
      return res.data.data.content;
    },
  });

  const { data: mechanics } = useQuery({
    queryKey: ['mechanics-rec', assignTarget?.id],
    queryFn: async () => {
      const res = await api.get<ApiResponse<Mechanic[]>>(`/mechanics/available?serviceRequestId=${assignTarget!.id}`);
      return res.data.data;
    },
    enabled: !!assignTarget,
  });

  const { data: jobCard } = useQuery({
    queryKey: ['job-card', jcTarget?.id],
    queryFn: async () => {
      try {
        const res = await api.get<ApiResponse<JobCard>>(`/service-requests/${jcTarget!.id}/job-card`);
        return res.data.data;
      } catch {
        return null;
      }
    },
    enabled: !!jcTarget,
  });

  const submitEstimate = useMutation({
    mutationFn: () =>
      api.post(`/service-requests/${estimateTarget!.id}/estimates`, {
        items: estItems,
        discountAmount: estDiscount,
        notes: estNotes,
      }),
    onSuccess: () => {
      toast.success('Estimate submitted for customer approval');
      setEstimateTarget(null);
      qc.invalidateQueries({ queryKey: ['service-requests'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const assignMut = useMutation({
    mutationFn: (mechanicUserId: number) =>
      api.patch(`/service-requests/${assignTarget!.id}/assign`, { mechanicId: mechanicUserId, remarks: 'Assigned by advisor' }),
    onSuccess: () => {
      toast.success('Mechanic assigned');
      setAssignTarget(null);
      qc.invalidateQueries({ queryKey: ['service-requests'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const saveJcMut = useMutation({
    mutationFn: () =>
      api.post(`/service-requests/${jcTarget!.id}/job-card`, {
        requiredRepairs: jcRepairs || jobCard?.requiredRepairs || '',
        requiredPartsNotes: jcParts || jobCard?.requiredPartsNotes || '',
        checklistSummary: 'Advisor job card checklist',
        vehicleConditionNotes: 'Inspected at reception',
      }),
    onSuccess: () => {
      toast.success('Digital job card saved with QR code');
      qc.invalidateQueries({ queryKey: ['job-card', jcTarget?.id] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const qcMut = useMutation({
    mutationFn: (passed: boolean) =>
      api.post(`/service-requests/${qcTarget!.id}/quality-check`, { passed, notes: qcNotes }),
    onSuccess: () => {
      toast.success('Quality inspection recorded');
      setQcTarget(null);
      setQcNotes('');
      qc.invalidateQueries({ queryKey: ['service-requests'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const invoiceMut = useMutation({
    mutationFn: () =>
      api.post(`/service-requests/${invoiceTarget!.id}/invoice`, {
        additionalCharges: invAdd,
        discountAmount: invDiscount,
        notes: 'Finalized by service advisor',
        previewOnly: false,
      }),
    onSuccess: () => {
      toast.success('Invoice finalized!');
      setInvoiceTarget(null);
      qc.invalidateQueries({ queryKey: ['service-requests'] });
      qc.invalidateQueries({ queryKey: ['invoices'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const deliverMut = useMutation({
    mutationFn: (id: number) =>
      api.patch(`/service-requests/${id}/status`, { status: 'DELIVERED', remarks: 'Vehicle delivered to customer.' }),
    onSuccess: () => {
      toast.success('Vehicle delivered & maintenance reminder generated!');
      qc.invalidateQueries({ queryKey: ['service-requests'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  return (
    <div>
      <PageHeader title="Service Requests & Operations" description="Manage job cards, cost estimates, mechanic assignments, QC, invoicing, and delivery." />

      <div className="mb-4 relative max-w-sm">
        <Search className="absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
        <input className="input pl-9" placeholder="Search SR #, reg #, customer..." value={search} onChange={(e) => setSearch(e.target.value)} />
      </div>

      {isLoading ? (
        <SkeletonRows rows={4} />
      ) : (
        <div className="card overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">SR #</th>
                <th className="px-4 py-3">Customer / Vehicle</th>
                <th className="px-4 py-3">Service</th>
                <th className="px-4 py-3">Mechanic</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Total</th>
                <th className="px-4 py-3 text-right">Workflow Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {data?.map((sr) => (
                <tr key={sr.id} className="hover:bg-slate-50">
                  <td className="px-4 py-3 font-mono text-xs font-bold">{sr.requestNumber}</td>
                  <td className="px-4 py-3">
                    <div className="font-semibold text-[#0F172A]">{sr.customerName}</div>
                    <div className="text-xs text-slate-500">{sr.vehicleRegistration} · {sr.vehicleLabel}</div>
                  </td>
                  <td className="px-4 py-3 text-xs">{sr.serviceTypeName}</td>
                  <td className="px-4 py-3 text-xs">{sr.mechanicName || '—'}</td>
                  <td className="px-4 py-3">
                    <StatusBadge status={sr.status} />
                    <div className="mt-0.5 text-[10px] text-slate-400">Approval: {humanizeEnum(sr.approvalStatus)}</div>
                  </td>
                  <td className="px-4 py-3 text-xs font-semibold">{formatCurrency(sr.estimatedTotalCost)}</td>
                  <td className="px-4 py-3 text-right">
                    <div className="flex flex-wrap justify-end gap-1.5">
                      <button
                        type="button"
                        className="btn-secondary py-1 px-2 text-xs"
                        onClick={() => {
                          setJcTarget(sr);
                          setJcRepairs(sr.inspectionFindings || '');
                          setJcParts('');
                        }}
                      >
                        <QrCode className="h-3 w-3" /> Job Card
                      </button>
                      {sr.status !== 'DELIVERED' && sr.status !== 'CANCELLED' && (
                        <button
                          type="button"
                          className="btn-secondary py-1 px-2 text-xs"
                          onClick={() => {
                            setEstimateTarget(sr);
                            setEstItems([{ itemType: 'LABOR', description: sr.serviceTypeName, quantity: 1, unitPrice: sr.estimatedLaborCharges || 1500, taxRate: 18 }]);
                          }}
                        >
                          Estimate
                        </button>
                      )}
                      {sr.approvalStatus === 'APPROVED' && (sr.status === 'APPROVED' || sr.status === 'ASSIGNED') && (
                        <button type="button" className="btn-primary py-1 px-2 text-xs" onClick={() => setAssignTarget(sr)}>
                          Assign
                        </button>
                      )}
                      {(sr.status === 'SERVICE_COMPLETED' || sr.status === 'QUALITY_CHECK') && (
                        <button type="button" className="btn-primary py-1 px-2 text-xs bg-emerald-600 hover:bg-emerald-700" onClick={() => setQcTarget(sr)}>
                          QC Check
                        </button>
                      )}
                      {(sr.status === 'SERVICE_COMPLETED' || sr.status === 'QUALITY_CHECK' || sr.status === 'READY_FOR_DELIVERY') && !sr.invoiceId && (
                        <button type="button" className="btn-primary py-1 px-2 text-xs" onClick={() => setInvoiceTarget(sr)}>
                          Generate Invoice
                        </button>
                      )}
                      {sr.status === 'READY_FOR_DELIVERY' && sr.invoicePaymentStatus === 'PAID' && (
                        <button type="button" className="btn-primary py-1 px-2 text-xs bg-emerald-600 hover:bg-emerald-700" onClick={() => deliverMut.mutate(sr.id)}>
                          Deliver Vehicle
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* Job Card Modal with QR */}
      <Modal open={!!jcTarget} onClose={() => setJcTarget(null)} title={`Digital Job Card — ${jcTarget?.requestNumber ?? ''}`} size="lg">
        <div className="grid gap-4 md:grid-cols-3">
          <div className="md:col-span-2 space-y-3">
            <div>
              <label className="label">Required Repairs</label>
              <textarea rows={3} className="input" defaultValue={jobCard?.requiredRepairs || jcRepairs} onChange={(e) => setJcRepairs(e.target.value)} />
            </div>
            <div>
              <label className="label">Required Spare Parts Notes</label>
              <textarea rows={2} className="input" defaultValue={jobCard?.requiredPartsNotes || jcParts} onChange={(e) => setJcParts(e.target.value)} />
            </div>
            <button type="button" className="btn-primary" onClick={() => saveJcMut.mutate()} disabled={saveJcMut.isPending}>
              Save Job Card
            </button>
          </div>
          <div className="flex flex-col items-center justify-center rounded-xl border border-slate-200 bg-slate-50 p-4 text-center">
            {jobCard?.qrCodeDataUrl ? (
              <>
                <img src={jobCard.qrCodeDataUrl} alt="Job Card QR Code" className="h-36 w-36 rounded bg-white p-1 border" />
                <p className="mt-2 font-mono text-[11px] text-slate-600">{jobCard.qrPayload}</p>
                <p className="text-[10px] text-slate-400">Opaque ref only — no customer PII</p>
              </>
            ) : (
              <p className="text-xs text-slate-500">Save job card to generate QR code.</p>
            )}
          </div>
        </div>
      </Modal>

      {/* Estimate Modal */}
      <Modal open={!!estimateTarget} onClose={() => setEstimateTarget(null)} title={`Submit Estimate — ${estimateTarget?.requestNumber ?? ''}`} size="lg">
        <div className="space-y-3">
          {estItems.map((it, idx) => (
            <div key={idx} className="grid gap-2 sm:grid-cols-12 items-center">
              <select
                className="input sm:col-span-2"
                value={it.itemType}
                onChange={(e) => setEstItems((arr) => arr.map((x, i) => (i === idx ? { ...x, itemType: e.target.value as any } : x)))}
              >
                <option value="LABOR">Labor</option>
                <option value="PART">Part</option>
                <option value="ADDITIONAL">Other</option>
              </select>
              <input
                className="input sm:col-span-4"
                placeholder="Description"
                value={it.description}
                onChange={(e) => setEstItems((arr) => arr.map((x, i) => (i === idx ? { ...x, description: e.target.value } : x)))}
              />
              <input
                type="number"
                min={1}
                className="input sm:col-span-2"
                value={it.quantity}
                onChange={(e) => setEstItems((arr) => arr.map((x, i) => (i === idx ? { ...x, quantity: Number(e.target.value) } : x)))}
              />
              <input
                type="number"
                min={0}
                className="input sm:col-span-3"
                value={it.unitPrice}
                onChange={(e) => setEstItems((arr) => arr.map((x, i) => (i === idx ? { ...x, unitPrice: Number(e.target.value) } : x)))}
              />
              <button
                type="button"
                disabled={estItems.length <= 1}
                onClick={() => setEstItems((arr) => arr.filter((_, i) => i !== idx))}
                className="sm:col-span-1 text-xs font-semibold text-red-600 hover:underline disabled:opacity-30"
                title="Remove row"
              >
                Remove
              </button>
            </div>
          ))}
          <button
            type="button"
            className="btn-secondary text-xs py-1"
            onClick={() => setEstItems((arr) => [...arr, { itemType: 'PART', description: '', quantity: 1, unitPrice: 0, taxRate: 18 }])}
          >
            <Plus className="h-3.5 w-3.5" /> Add Line Item
          </button>
          {(() => {
            const sub = estItems.reduce((sum, x) => sum + (Number(x.quantity) || 0) * (Number(x.unitPrice) || 0), 0);
            const tax = estItems.reduce((sum, x) => sum + (Number(x.quantity) || 0) * (Number(x.unitPrice) || 0) * ((Number(x.taxRate) || 18) / 100), 0);
            const total = Math.max(0, sub - (Number(estDiscount) || 0) + tax);
            return (
              <div className="rounded-lg border border-slate-200 bg-slate-50 p-3 text-xs flex flex-wrap justify-between gap-2">
                <span>Subtotal: <strong>{formatCurrency(sub)}</strong></span>
                <span>Est. Tax: <strong>{formatCurrency(tax)}</strong></span>
                <span>Discount: <strong>-{formatCurrency(estDiscount)}</strong></span>
                <span className="text-[#2563EB] font-bold">Est. Grand Total: {formatCurrency(total)}</span>
              </div>
            );
          })()}
          <div className="grid gap-3 sm:grid-cols-2 pt-2">
            <div>
              <label className="label">Discount (INR)</label>
              <input type="number" className="input" value={estDiscount} onChange={(e) => setEstDiscount(Number(e.target.value))} />
            </div>
            <div>
              <label className="label">Notes</label>
              <input className="input" value={estNotes} onChange={(e) => setEstNotes(e.target.value)} />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" className="btn-secondary" onClick={() => setEstimateTarget(null)}>Cancel</button>
            <button type="button" className="btn-primary" disabled={submitEstimate.isPending} onClick={() => submitEstimate.mutate()}>
              Submit for Approval
            </button>
          </div>
        </div>
      </Modal>

      {/* Mechanic Assignment Modal */}
      <Modal open={!!assignTarget} onClose={() => setAssignTarget(null)} title={`Assign Mechanic — ${assignTarget?.requestNumber ?? ''}`} size="lg">
        <div className="space-y-2.5">
          {mechanics?.map((m) => (
            <div key={m.id} className="flex items-center justify-between rounded-lg border border-slate-200 p-3">
              <div>
                <div className="flex items-center gap-2">
                  <span className="font-semibold text-[#0F172A]">{m.fullName}</span>
                  {m.recommended && (
                    <span className="rounded-full bg-emerald-100 px-2 py-0.5 text-[10px] font-bold text-emerald-700">
                      Recommended
                    </span>
                  )}
                </div>
                <p className="text-xs text-slate-500">
                  {humanizeEnum(m.specialization)} · {m.experienceYears}y exp · Load: {m.activeJobCount}/{m.maxActiveJobs}
                </p>
                <p className="text-[11px] text-slate-400">{m.recommendationReason}</p>
              </div>
              <button
                type="button"
                className="btn-primary py-1.5 text-xs"
                disabled={assignMut.isPending || m.activeJobCount >= m.maxActiveJobs}
                onClick={() => assignMut.mutate(m.userId)}
              >
                Assign
              </button>
            </div>
          ))}
        </div>
      </Modal>

      {/* Quality Check Modal */}
      <Modal open={!!qcTarget} onClose={() => setQcTarget(null)} title={`Quality Inspection — ${qcTarget?.requestNumber ?? ''}`}>
        <div className="space-y-4">
          <textarea rows={3} className="input" placeholder="Inspection notes..." value={qcNotes} onChange={(e) => setQcNotes(e.target.value)} />
          <div className="flex justify-end gap-2">
            <button type="button" className="btn-danger" onClick={() => qcMut.mutate(false)}>
              <XCircle className="h-4 w-4" /> Fail (Rework)
            </button>
            <button type="button" className="btn-primary bg-emerald-600 hover:bg-emerald-700" onClick={() => qcMut.mutate(true)}>
              <CheckCircle2 className="h-4 w-4" /> Pass QC
            </button>
          </div>
        </div>
      </Modal>

      {/* Generate Invoice Modal */}
      <Modal open={!!invoiceTarget} onClose={() => setInvoiceTarget(null)} title={`Finalize Invoice — ${invoiceTarget?.requestNumber ?? ''}`}>
        <div className="space-y-3">
          <p className="text-xs text-slate-600">
            Parts charges are calculated automatically from actual net consumed spare parts using historical snapshot prices.
          </p>
          <div>
            <label className="label">Additional Charges (INR)</label>
            <input type="number" className="input" value={invAdd} onChange={(e) => setInvAdd(Number(e.target.value))} />
          </div>
          <div>
            <label className="label">Discount (INR)</label>
            <input type="number" className="input" value={invDiscount} onChange={(e) => setInvDiscount(Number(e.target.value))} />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" className="btn-secondary" onClick={() => setInvoiceTarget(null)}>Cancel</button>
            <button type="button" className="btn-primary" disabled={invoiceMut.isPending} onClick={() => invoiceMut.mutate()}>
              Finalize Tax Invoice
            </button>
          </div>
        </div>
      </Modal>
    </div>
  );
}

export function AdvisorCustomersPage() {
  const [search, setSearch] = useState('');
  const { data, isLoading } = useQuery({
    queryKey: ['staff-customers', search],
    queryFn: async () => {
      const res = await api.get<ApiResponse<PageResponse<User>>>(`/customers?size=50${search ? `&search=${encodeURIComponent(search)}` : ''}`);
      return res.data.data.content;
    },
  });

  return (
    <div>
      <PageHeader title="Customer Records" description="Directory of registered vehicle owners." />
      <div className="mb-4 relative max-w-sm">
        <Search className="absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
        <input className="input pl-9" placeholder="Search name, email, phone..." value={search} onChange={(e) => setSearch(e.target.value)} />
      </div>
      {isLoading ? (
        <SkeletonRows rows={4} />
      ) : (
        <div className="card overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">Name</th>
                <th className="px-4 py-3">Email</th>
                <th className="px-4 py-3">Mobile</th>
                <th className="px-4 py-3">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {data?.map((c) => (
                <tr key={c.id}>
                  <td className="px-4 py-3 font-semibold">{c.fullName}</td>
                  <td className="px-4 py-3 text-slate-600">{c.email}</td>
                  <td className="px-4 py-3 text-slate-600">{c.mobileNumber}</td>
                  <td className="px-4 py-3"><StatusBadge status={c.active ? 'ACTIVE' : 'CANCELLED'} label={c.active ? 'Active' : 'Inactive'} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
