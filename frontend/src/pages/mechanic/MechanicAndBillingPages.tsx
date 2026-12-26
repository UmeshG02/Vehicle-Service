import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { CheckCircle2, Circle, Download, IndianRupee, Package, Play, Pause, Send, Wrench } from 'lucide-react';
import { toast } from 'sonner';
import { api, getApiError } from '../../api/client';
import { EmptyState, Modal, PageHeader, SkeletonRows, StatCard, StatusBadge } from '../../components/ui';
import type { ApiResponse, Invoice, PageResponse, PartsUsage, PaymentMethod, ServiceRequest, SparePart } from '../../types';
import { formatCurrency, formatDate } from '../../utils/format';

export function StaffBillingPage() {
  const qc = useQueryClient();
  const [payTarget, setPayTarget] = useState<Invoice | null>(null);
  const [amount, setAmount] = useState(0);
  const [method, setMethod] = useState<PaymentMethod>('UPI');
  const [note, setNote] = useState('');

  const { data, isLoading } = useQuery({
    queryKey: ['invoices'],
    queryFn: async () => {
      const res = await api.get<ApiResponse<PageResponse<Invoice>>>('/invoices?size=50');
      return res.data.data.content;
    },
  });

  const payMut = useMutation({
    mutationFn: () =>
      api.post(`/invoices/${payTarget!.id}/payments`, {
        amount,
        paymentMethod: method,
        transactionNote: note || 'Recorded at service desk (offline/simulated)',
        idempotencyKey: `ui-${payTarget!.id}-${Date.now()}`,
      }),
    onSuccess: () => {
      toast.success('Payment recorded (offline/simulated)');
      setPayTarget(null);
      qc.invalidateQueries({ queryKey: ['invoices'] });
      qc.invalidateQueries({ queryKey: ['service-requests'] });
      qc.invalidateQueries({ queryKey: ['dashboard'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const downloadPdf = async (inv: Invoice) => {
    try {
      const res = await api.get(`/invoices/${inv.id}/pdf`, { responseType: 'blob' });
      const url = URL.createObjectURL(new Blob([res.data], { type: 'application/pdf' }));
      const a = document.createElement('a');
      a.href = url;
      a.download = `${inv.invoiceNumber}.pdf`;
      a.click();
      URL.revokeObjectURL(url);
    } catch (err) {
      toast.error(getApiError(err));
    }
  };

  return (
    <div>
      <PageHeader title="Billing & Payments" description="Finalize invoices, download PDFs, and record offline/simulated payments." />
      {isLoading ? (
        <SkeletonRows rows={4} />
      ) : (
        <div className="card overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">Invoice #</th>
                <th className="px-4 py-3">Customer / Vehicle</th>
                <th className="px-4 py-3">Date</th>
                <th className="px-4 py-3 text-right">Total</th>
                <th className="px-4 py-3 text-right">Paid</th>
                <th className="px-4 py-3 text-right">Due</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {data?.map((inv) => (
                <tr key={inv.id} className="hover:bg-slate-50">
                  <td className="px-4 py-3 font-mono text-xs font-bold">{inv.invoiceNumber}</td>
                  <td className="px-4 py-3">
                    <div className="font-medium">{inv.customerName}</div>
                    <div className="text-xs text-slate-500">{inv.vehicleRegistration} · {inv.requestNumber}</div>
                  </td>
                  <td className="px-4 py-3 text-xs">{formatDate(inv.invoiceDate)}</td>
                  <td className="px-4 py-3 text-right font-semibold">{formatCurrency(inv.grandTotal)}</td>
                  <td className="px-4 py-3 text-right text-emerald-700">{formatCurrency(inv.amountPaid)}</td>
                  <td className="px-4 py-3 text-right text-red-600">{formatCurrency(inv.outstandingAmount)}</td>
                  <td className="px-4 py-3"><StatusBadge status={inv.paymentStatus} /></td>
                  <td className="px-4 py-3 text-right space-x-1.5 whitespace-nowrap">
                    <button type="button" onClick={() => downloadPdf(inv)} className="btn-secondary py-1 px-2 text-xs">
                      <Download className="h-3.5 w-3.5" /> PDF
                    </button>
                    {inv.paymentStatus !== 'PAID' && (
                      <button
                        type="button"
                        className="btn-primary py-1 px-2 text-xs"
                        onClick={() => {
                          setPayTarget(inv);
                          setAmount(inv.outstandingAmount);
                          setNote('');
                        }}
                      >
                        <IndianRupee className="h-3.5 w-3.5" /> Record Payment
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <Modal open={!!payTarget} onClose={() => setPayTarget(null)} title={`Record Payment — ${payTarget?.invoiceNumber ?? ''}`}>
        <div className="space-y-3">
          <div className="rounded-lg border border-amber-200 bg-amber-50 p-2.5 text-xs text-amber-800">
            Simulated / Offline Payment Recording — no external payment gateway charge is made.
          </div>
          <div>
            <label className="label">Amount (INR) — Due: {formatCurrency(payTarget?.outstandingAmount)}</label>
            <input type="number" step="0.01" className="input" value={amount} onChange={(e) => setAmount(Number(e.target.value))} />
          </div>
          <div>
            <label className="label">Payment Method</label>
            <select className="input" value={method} onChange={(e) => setMethod(e.target.value as PaymentMethod)}>
              <option value="CASH">Cash</option>
              <option value="UPI">UPI</option>
              <option value="CARD">Card</option>
              <option value="BANK_TRANSFER">Bank Transfer</option>
            </select>
          </div>
          <div>
            <label className="label">Note</label>
            <input className="input" placeholder="Reference / receipt note" value={note} onChange={(e) => setNote(e.target.value)} />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" className="btn-secondary" onClick={() => setPayTarget(null)}>Cancel</button>
            <button type="button" className="btn-primary" disabled={payMut.isPending} onClick={() => payMut.mutate()}>
              Save Payment
            </button>
          </div>
        </div>
      </Modal>
    </div>
  );
}

export function MechanicWorkspacePage({ mode = 'assigned' }: { mode?: 'overview' | 'assigned' | 'completed' }) {
  const qc = useQueryClient();
  const [partTarget, setPartTarget] = useState<ServiceRequest | null>(null);
  const [selectedPartId, setSelectedPartId] = useState<string>('');
  const [qty, setQty] = useState(1);

  const { data: jobs, isLoading } = useQuery({
    queryKey: ['mechanic-jobs'],
    queryFn: async () => {
      const res = await api.get<ApiResponse<ServiceRequest[]>>('/mechanics/me/jobs');
      return res.data.data;
    },
  });

  const { data: parts } = useQuery({
    queryKey: ['parts-for-mechanic'],
    queryFn: async () => {
      const res = await api.get<ApiResponse<PageResponse<SparePart>>>('/parts?size=100');
      return res.data.data.content;
    },
    enabled: !!partTarget,
  });

  const { data: usedParts } = useQuery({
    queryKey: ['used-parts', partTarget?.id],
    queryFn: async () => {
      const res = await api.get<ApiResponse<PartsUsage[]>>(`/service-requests/${partTarget!.id}/parts`);
      return res.data.data;
    },
    enabled: !!partTarget,
  });

  const statusMut = useMutation({
    mutationFn: ({ id, status, remarks }: { id: number; status: string; remarks: string }) =>
      api.patch(`/service-requests/${id}/status`, { status, remarks }),
    onSuccess: () => {
      toast.success('Job status updated');
      qc.invalidateQueries({ queryKey: ['mechanic-jobs'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const taskMut = useMutation({
    mutationFn: ({ srId, taskId, completed }: { srId: number; taskId: number; completed: boolean }) =>
      api.patch(`/service-requests/${srId}/tasks/${taskId}`, { completed }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['mechanic-jobs'] }),
    onError: (err) => toast.error(getApiError(err)),
  });

  const issuePartMut = useMutation({
    mutationFn: () =>
      api.post(`/service-requests/${partTarget!.id}/parts`, {
        sparePartId: Number(selectedPartId || parts?.[0]?.id),
        quantity: qty,
        reserveOnly: false,
        idempotencyKey: `mec-${partTarget!.id}-${selectedPartId}-${Date.now()}`,
      }),
    onSuccess: () => {
      toast.success('Spare part issued & deducted from inventory');
      qc.invalidateQueries({ queryKey: ['used-parts', partTarget?.id] });
      qc.invalidateQueries({ queryKey: ['parts-for-mechanic'] });
      qc.invalidateQueries({ queryKey: ['mechanic-jobs'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const returnPartMut = useMutation({
    mutationFn: ({ usageId, quantity }: { usageId: number; quantity: number }) =>
      api.post(`/service-requests/${partTarget!.id}/parts/return`, {
        partsUsageId: usageId,
        quantity,
        remarks: 'Unused part returned by mechanic',
      }),
    onSuccess: () => {
      toast.success('Unused spare part returned to stock');
      qc.invalidateQueries({ queryKey: ['used-parts', partTarget?.id] });
      qc.invalidateQueries({ queryKey: ['parts-for-mechanic'] });
      qc.invalidateQueries({ queryKey: ['mechanic-jobs'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const all = jobs || [];
  const activeCount = all.filter((j) => ['ASSIGNED', 'IN_PROGRESS', 'WAITING_FOR_PARTS'].includes(j.status)).length;
  const doneCount = all.filter((j) => ['SERVICE_COMPLETED', 'QUALITY_CHECK', 'READY_FOR_DELIVERY', 'DELIVERED'].includes(j.status)).length;

  const filtered =
    mode === 'completed'
      ? all.filter((j) => ['SERVICE_COMPLETED', 'QUALITY_CHECK', 'READY_FOR_DELIVERY', 'DELIVERED'].includes(j.status))
      : all.filter((j) => !['DELIVERED', 'CANCELLED'].includes(j.status));

  return (
    <div>
      <PageHeader
        title={mode === 'overview' ? 'Mechanic Overview' : mode === 'completed' ? 'Completed Jobs' : 'Assigned & Active Jobs'}
        description="Execute service checklists, consume spare parts, and submit completed work for QC."
      />

      {mode === 'overview' && (
        <div className="mb-6 grid gap-4 sm:grid-cols-3">
          <StatCard title="Active Jobs" value={activeCount} icon={Wrench} accent="blue" />
          <StatCard title="Completed / QC" value={doneCount} icon={CheckCircle2} accent="emerald" />
          <StatCard title="Total Assigned" value={all.length} icon={Package} accent="navy" />
        </div>
      )}

      {isLoading ? (
        <SkeletonRows rows={3} />
      ) : filtered.length === 0 ? (
        <EmptyState icon={Wrench} title="No jobs in this queue" description="New jobs assigned by service advisors will appear here." />
      ) : (
        <div className="space-y-4">
          {filtered.map((job) => (
            <div key={job.id} className="card p-5">
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-mono text-sm font-bold text-[#0F172A]">{job.requestNumber}</span>
                    <StatusBadge status={job.status} />
                  </div>
                  <p className="mt-1 text-sm font-medium text-slate-700">
                    {job.vehicleLabel} ({job.vehicleRegistration}) · {job.serviceTypeName}
                  </p>
                  {job.customerComplaints && (
                    <p className="mt-1 text-xs text-slate-500">Issue: {job.customerComplaints}</p>
                  )}
                </div>

                <div className="flex flex-wrap gap-2">
                  {(job.status === 'ASSIGNED' || job.status === 'WAITING_FOR_PARTS') && (
                    <button
                      type="button"
                      className="btn-primary py-1.5 text-xs"
                      onClick={() => statusMut.mutate({ id: job.id, status: 'IN_PROGRESS', remarks: 'Mechanic started work.' })}
                    >
                      <Play className="h-3.5 w-3.5" /> Start Work
                    </button>
                  )}
                  {job.status === 'IN_PROGRESS' && (
                    <>
                      <button
                        type="button"
                        className="btn-secondary py-1.5 text-xs"
                        onClick={() => {
                          setPartTarget(job);
                          setSelectedPartId('');
                          setQty(1);
                        }}
                      >
                        <Package className="h-3.5 w-3.5" /> Request Part
                      </button>
                      <button
                        type="button"
                        className="btn-secondary py-1.5 text-xs text-amber-700"
                        onClick={() => statusMut.mutate({ id: job.id, status: 'WAITING_FOR_PARTS', remarks: 'Paused awaiting spare parts.' })}
                      >
                        <Pause className="h-3.5 w-3.5" /> Wait Parts
                      </button>
                      <button
                        type="button"
                        className="btn-primary py-1.5 text-xs bg-emerald-600 hover:bg-emerald-700"
                        onClick={() => statusMut.mutate({ id: job.id, status: 'SERVICE_COMPLETED', remarks: 'All mandatory tasks complete.' })}
                      >
                        <Send className="h-3.5 w-3.5" /> Complete & Submit QC
                      </button>
                    </>
                  )}
                </div>
              </div>

              {job.tasks.length > 0 && (
                <div className="mt-4 border-t border-slate-100 pt-3 space-y-2">
                  <p className="text-xs font-semibold uppercase text-slate-500">Service Checklist</p>
                  {job.tasks.map((t) => (
                    <button
                      key={t.id}
                      type="button"
                      onClick={() => taskMut.mutate({ srId: job.id, taskId: t.id, completed: !t.completed })}
                      className="flex w-full items-center gap-2 rounded-lg border border-slate-200 px-3 py-2 text-left text-xs transition hover:bg-slate-50"
                    >
                      {t.completed ? (
                        <CheckCircle2 className="h-4 w-4 text-emerald-600 shrink-0" />
                      ) : (
                        <Circle className="h-4 w-4 text-slate-300 shrink-0" />
                      )}
                      <span className={t.completed ? 'line-through text-slate-500' : 'text-[#0F172A] font-medium'}>
                        {t.title} {t.mandatory && <span className="text-red-500">*</span>}
                      </span>
                    </button>
                  ))}
                </div>
              )}
            </div>
          ))}
        </div>
      )}

      <Modal open={!!partTarget} onClose={() => setPartTarget(null)} title={`Spare Parts — ${partTarget?.requestNumber ?? ''}`} size="lg">
        <div className="space-y-4">
          <div className="space-y-3">
            <div>
              <label className="label">Issue New Spare Part</label>
              <select className="input" value={selectedPartId || parts?.[0]?.id || ''} onChange={(e) => setSelectedPartId(e.target.value)}>
                {parts?.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.sku} — {p.name} (Avail: {p.unreservedQuantity}, {formatCurrency(p.sellingPrice)})
                  </option>
                ))}
              </select>
            </div>
            <div className="flex items-end gap-3">
              <div className="w-32">
                <label className="label">Quantity</label>
                <input type="number" min={1} className="input" value={qty} onChange={(e) => setQty(Number(e.target.value))} />
              </div>
              <button type="button" className="btn-primary" disabled={issuePartMut.isPending} onClick={() => issuePartMut.mutate()}>
                Issue Part
              </button>
            </div>
          </div>

          <div className="border-t border-slate-200 pt-3">
            <p className="mb-2 text-xs font-semibold uppercase text-slate-500">Issued / Reserved Parts on This Job</p>
            {!usedParts || usedParts.length === 0 ? (
              <p className="text-xs text-slate-500">No spare parts issued for this job yet.</p>
            ) : (
              <div className="space-y-2">
                {usedParts.map((u) => (
                  <div key={u.id} className="flex items-center justify-between rounded-lg border border-slate-200 p-2.5 text-xs">
                    <div>
                      <span className="font-semibold text-[#0F172A]">{u.partName}</span>{' '}
                      <span className="font-mono text-slate-500">({u.sku})</span>
                      <div className="text-slate-500">
                        Net Qty: <strong>{u.netQuantity}</strong> / {u.quantity} · Snapshot: {formatCurrency(u.unitPriceSnapshot)} · {u.status}
                      </div>
                    </div>
                    {u.netQuantity > 0 && (
                      <button
                        type="button"
                        className="btn-secondary py-1 px-2 text-xs"
                        disabled={returnPartMut.isPending}
                        onClick={() => returnPartMut.mutate({ usageId: u.id, quantity: 1 })}
                      >
                        Return 1
                      </button>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="flex justify-end pt-1">
            <button type="button" className="btn-secondary" onClick={() => setPartTarget(null)}>Done</button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
