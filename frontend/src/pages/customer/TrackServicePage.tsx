import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Activity, CheckCircle2, Circle, FileCheck, Loader2, XCircle } from 'lucide-react';
import { toast } from 'sonner';
import { api, getApiError } from '../../api/client';
import { ServiceTimeline } from '../../components/ServiceTimeline';
import { EmptyState, PageHeader, SkeletonRows, StatusBadge } from '../../components/ui';
import { useRealtime } from '../../context/RealtimeContext';
import type { ApiResponse, Estimate, PageResponse, ServiceRequest, StatusHistory } from '../../types';
import { formatCurrency, formatDateTime, humanizeEnum } from '../../utils/format';

export function TrackServicePage() {
  const { id } = useParams();
  const qc = useQueryClient();
  const { client, connected } = useRealtime();
  const [decisionRemarks, setDecisionRemarks] = useState('');

  const { data: allRequests, isLoading: listLoading } = useQuery({
    queryKey: ['customer-service-requests'],
    queryFn: async () => {
      const res = await api.get<ApiResponse<PageResponse<ServiceRequest>>>('/service-requests?size=50');
      return res.data.data.content;
    },
  });

  const activeId = id ? Number(id) : allRequests?.[0]?.id;

  const { data: sr, isLoading: srLoading } = useQuery({
    queryKey: ['service-request', activeId],
    queryFn: async () => {
      const res = await api.get<ApiResponse<ServiceRequest>>(`/service-requests/${activeId}`);
      return res.data.data;
    },
    enabled: !!activeId,
    refetchInterval: connected ? false : 15000,
  });

  const { data: timeline } = useQuery({
    queryKey: ['service-timeline', activeId],
    queryFn: async () => {
      const res = await api.get<ApiResponse<StatusHistory[]>>(`/service-requests/${activeId}/timeline`);
      return res.data.data;
    },
    enabled: !!activeId,
  });

  const { data: estimates } = useQuery({
    queryKey: ['service-estimates', activeId],
    queryFn: async () => {
      const res = await api.get<ApiResponse<Estimate[]>>(`/service-requests/${activeId}/estimates`);
      return res.data.data;
    },
    enabled: !!activeId,
  });

  // Subscribe to authorized per-request WebSocket topic
  useEffect(() => {
    if (!client || !connected || !activeId) return;
    const sub = client.subscribe(`/topic/service-requests/${activeId}`, (msg) => {
      try {
        const evt = JSON.parse(msg.body);
        toast.info(`Live Update: ${humanizeEnum(evt.newStatus)}`, {
          description: evt.remarks || `Request ${evt.requestNumber} updated.`,
        });
        qc.invalidateQueries({ queryKey: ['service-request', activeId] });
        qc.invalidateQueries({ queryKey: ['service-timeline', activeId] });
        qc.invalidateQueries({ queryKey: ['service-estimates', activeId] });
      } catch {
        // ignore
      }
    });
    return () => sub.unsubscribe();
  }, [client, connected, activeId, qc]);

  const estimateDecision = useMutation({
    mutationFn: ({ estimateId, action }: { estimateId: number; action: 'approve' | 'reject' }) =>
      api.patch(`/estimates/${estimateId}/${action}`, { remarks: decisionRemarks }),
    onSuccess: (_, vars) => {
      toast.success(vars.action === 'approve' ? 'Estimate approved! Workshop notified.' : 'Estimate rejected.');
      setDecisionRemarks('');
      qc.invalidateQueries({ queryKey: ['service-request', activeId] });
      qc.invalidateQueries({ queryKey: ['service-timeline', activeId] });
      qc.invalidateQueries({ queryKey: ['service-estimates', activeId] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  if (listLoading) return <SkeletonRows rows={4} />;
  if (!allRequests || allRequests.length === 0) {
    return (
      <div>
        <PageHeader title="Track Service" description="Live workshop updates and estimate approvals." />
        <EmptyState
          icon={Activity}
          title="No active or past service requests"
          description="Once your appointment is checked in, live tracking appears here."
          action={<Link to="/customer/book" className="btn-primary">Book a Service</Link>}
        />
      </div>
    );
  }

  return (
    <div>
      <PageHeader
        title="Live Service Tracking"
        description={connected ? 'Connected to real-time updates via WebSocket.' : 'Synced automatically via REST API.'}
      />

      {/* Selector strip */}
      <div className="mb-5 flex gap-2 overflow-x-auto pb-1">
        {allRequests.map((r) => (
          <Link
            key={r.id}
            to={`/customer/track/${r.id}`}
            className={`shrink-0 rounded-xl border px-3.5 py-2 text-xs transition ${
              r.id === activeId
                ? 'border-[#2563EB] bg-blue-50 text-[#2563EB] font-semibold'
                : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
            }`}
          >
            <div className="font-mono font-bold">{r.requestNumber}</div>
            <div className="text-[11px]">{r.vehicleRegistration}</div>
          </Link>
        ))}
      </div>

      {srLoading || !sr ? (
        <SkeletonRows rows={4} />
      ) : (
        <div className="space-y-6">
          {/* Header summary */}
          <div className="card p-5">
            <div className="flex flex-wrap items-start justify-between gap-4">
              <div>
                <div className="flex items-center gap-2">
                  <h2 className="text-lg font-bold text-[#0F172A]">{sr.requestNumber}</h2>
                  <StatusBadge status={sr.status} />
                </div>
                <p className="mt-1 text-sm text-slate-600">
                  {sr.vehicleLabel} (<span className="font-mono">{sr.vehicleRegistration}</span>) · {sr.serviceTypeName}
                </p>
                <p className="mt-1 text-xs text-slate-500">
                  Advisor: <strong>{sr.advisorName || 'Pending'}</strong> · Mechanic:{' '}
                  <strong>{sr.mechanicName || 'Pending assignment'}</strong> · Odometer:{' '}
                  <strong>{sr.currentMileage.toLocaleString()} km</strong>
                </p>
              </div>
              <div className="text-right">
                <p className="text-xs text-slate-500">Estimated Total</p>
                <p className="text-xl font-bold text-[#0F172A]">{formatCurrency(sr.estimatedTotalCost)}</p>
                <p className="text-[11px] text-slate-500">Approval: {humanizeEnum(sr.approvalStatus)}</p>
              </div>
            </div>
          </div>

          {/* Pending/History Estimates */}
          {estimates && estimates.length > 0 && (
            <div className="card p-5">
              <h3 className="mb-3 flex items-center gap-2 text-base font-bold text-[#0F172A]">
                <FileCheck className="h-5 w-5 text-[#2563EB]" /> Cost Estimates & Revision History
              </h3>
              <div className="space-y-4">
                {estimates.map((est) => (
                  <div key={est.id} className="rounded-xl border border-slate-200 p-4">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div>
                        <span className="font-bold text-[#0F172A]">Revision #{est.revisionNumber}</span>
                        <span className="ml-2 text-xs text-slate-500">{formatDateTime(est.createdAt)}</span>
                      </div>
                      <StatusBadge status={est.status} />
                    </div>
                    <div className="mt-3 overflow-x-auto">
                      <table className="w-full text-left text-xs">
                        <thead className="border-b border-slate-200 text-slate-500">
                          <tr>
                            <th className="py-1.5">Type</th>
                            <th className="py-1.5">Description</th>
                            <th className="py-1.5 text-center">Qty</th>
                            <th className="py-1.5 text-right">Unit</th>
                            <th className="py-1.5 text-right">Tax %</th>
                            <th className="py-1.5 text-right">Line Total</th>
                          </tr>
                        </thead>
                        <tbody className="divide-y divide-slate-100">
                          {est.items.map((item, i) => (
                            <tr key={item.id ?? i}>
                              <td className="py-1.5">{item.itemType}</td>
                              <td className="py-1.5">{item.description}</td>
                              <td className="py-1.5 text-center">{item.quantity}</td>
                              <td className="py-1.5 text-right">{formatCurrency(item.unitPrice)}</td>
                              <td className="py-1.5 text-right">{item.taxRate}%</td>
                              <td className="py-1.5 text-right font-semibold">{formatCurrency(item.lineTotal)}</td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                    <div className="mt-3 flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 pt-3">
                      <div className="text-xs text-slate-600">
                        Tax: <strong>{formatCurrency(est.taxAmount)}</strong> · Discount:{' '}
                        <strong>{formatCurrency(est.discountAmount)}</strong>
                      </div>
                      <div className="text-base font-bold text-[#2563EB]">
                        Grand Total: {formatCurrency(est.grandTotal)}
                      </div>
                    </div>

                    {est.status === 'PENDING' && (
                      <div className="mt-4 rounded-lg bg-amber-50 border border-amber-200 p-3 space-y-2">
                        <p className="text-xs font-semibold text-amber-800">
                          Action required: Approve or reject this estimate before chargeable work starts.
                        </p>
                        <input
                          className="input bg-white"
                          placeholder="Optional remarks for service advisor..."
                          value={decisionRemarks}
                          onChange={(e) => setDecisionRemarks(e.target.value)}
                        />
                        <div className="flex gap-2">
                          <button
                            type="button"
                            className="btn-primary bg-emerald-600 hover:bg-emerald-700"
                            disabled={estimateDecision.isPending}
                            onClick={() => estimateDecision.mutate({ estimateId: est.id, action: 'approve' })}
                          >
                            {estimateDecision.isPending ? <Loader2 className="h-4 w-4 animate-spin" /> : <CheckCircle2 className="h-4 w-4" />}
                            Approve Estimate
                          </button>
                          <button
                            type="button"
                            className="btn-danger"
                            disabled={estimateDecision.isPending}
                            onClick={() => estimateDecision.mutate({ estimateId: est.id, action: 'reject' })}
                          >
                            <XCircle className="h-4 w-4" /> Reject
                          </button>
                        </div>
                      </div>
                    )}
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* Checklist */}
          <div className="grid gap-6 lg:grid-cols-3">
            <div className="card p-5 lg:col-span-2">
              <h3 className="mb-4 text-base font-bold text-[#0F172A]">Service Progress Timeline</h3>
              <ServiceTimeline currentStatus={sr.status} history={timeline || []} />
            </div>

            <div className="card p-5">
              <h3 className="mb-3 text-base font-bold text-[#0F172A]">Service Checklist</h3>
              {sr.tasks.length === 0 ? (
                <p className="text-sm text-slate-500">Checklist tasks will appear once inspection starts.</p>
              ) : (
                <ul className="space-y-2.5">
                  {sr.tasks.map((t) => (
                    <li key={t.id} className="flex items-start gap-2.5 text-sm">
                      {t.completed ? (
                        <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" />
                      ) : (
                        <Circle className="mt-0.5 h-4 w-4 shrink-0 text-slate-300" />
                      )}
                      <div>
                        <p className={`font-medium ${t.completed ? 'text-slate-700 line-through' : 'text-[#0F172A]'}`}>
                          {t.title}
                        </p>
                        {t.notes && <p className="text-xs text-slate-500">{t.notes}</p>}
                      </div>
                    </li>
                  ))}
                </ul>
              )}
              {sr.invoiceId && (
                <div className="mt-5 border-t border-slate-100 pt-4">
                  <Link to="/customer/invoices" className="btn-secondary w-full text-xs">
                    View Invoice ({humanizeEnum(sr.invoicePaymentStatus)})
                  </Link>
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
