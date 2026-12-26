import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { BellRing, CalendarCheck, Check, Star, X } from 'lucide-react';
import { toast } from 'sonner';
import { api, getApiError } from '../../api/client';
import { EmptyState, PageHeader, SkeletonRows, StatusBadge } from '../../components/ui';
import type { ApiResponse, Feedback, PageResponse, Reminder, ServiceRequest } from '../../types';
import { formatDate, formatDateTime } from '../../utils/format';

export function CustomerRemindersPage() {
  const qc = useQueryClient();

  const { data, isLoading } = useQuery({
    queryKey: ['reminders'],
    queryFn: async () => {
      const res = await api.get<ApiResponse<Reminder[]>>('/reminders');
      return res.data.data;
    },
  });

  const updateStatus = useMutation({
    mutationFn: ({ id, status }: { id: number; status: string }) =>
      api.patch(`/reminders/${id}/status`, { status }),
    onSuccess: () => {
      toast.success('Reminder updated');
      qc.invalidateQueries({ queryKey: ['reminders'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  return (
    <div>
      <PageHeader
        title="Maintenance Reminders"
        description="Automated service schedules calculated from completed services and mileage intervals."
      />
      {isLoading ? (
        <SkeletonRows rows={3} />
      ) : !data || data.length === 0 ? (
        <EmptyState icon={BellRing} title="No reminders right now" description="Reminders are generated automatically after vehicle delivery." />
      ) : (
        <div className="grid gap-4 md:grid-cols-2">
          {data.map((r) => (
            <div key={r.id} className="card p-5 flex flex-col justify-between gap-3">
              <div>
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <h3 className="font-bold text-[#0F172A]">{r.reminderType}</h3>
                    <p className="text-xs text-slate-500">
                      {r.vehicleLabel} · <span className="font-mono">{r.vehicleRegistration}</span>
                    </p>
                  </div>
                  <StatusBadge status={r.status} />
                </div>
                <div className="mt-3 flex flex-wrap gap-4 text-xs text-slate-600">
                  <span>Due Date: <strong>{formatDate(r.dueDate)}</strong></span>
                  {r.dueOdometer && <span>Due Odometer: <strong>{r.dueOdometer.toLocaleString()} km</strong></span>}
                </div>
                {r.notes && <p className="mt-2 text-xs text-slate-500">{r.notes}</p>}
              </div>
              <div className="flex flex-wrap items-center gap-2 border-t border-slate-100 pt-3">
                <Link
                  to={`/customer/book?vehicleId=${r.vehicleId}${r.serviceTypeId ? `&serviceTypeId=${r.serviceTypeId}` : ''}`}
                  className="btn-primary py-1.5 text-xs"
                >
                  <CalendarCheck className="h-3.5 w-3.5" /> Book Now
                </Link>
                {r.status !== 'COMPLETED' && r.status !== 'DISMISSED' && (
                  <>
                    <button
                      type="button"
                      className="btn-secondary py-1.5 text-xs"
                      onClick={() => updateStatus.mutate({ id: r.id, status: 'COMPLETED' })}
                    >
                      <Check className="h-3.5 w-3.5" /> Done
                    </button>
                    <button
                      type="button"
                      className="btn-secondary py-1.5 text-xs text-slate-500"
                      onClick={() => updateStatus.mutate({ id: r.id, status: 'DISMISSED' })}
                    >
                      <X className="h-3.5 w-3.5" /> Dismiss
                    </button>
                  </>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

export function CustomerFeedbackPage() {
  const qc = useQueryClient();
  const [selectedSr, setSelectedSr] = useState<string>('');
  const [overall, setOverall] = useState(5);
  const [quality, setQuality] = useState(5);
  const [behavior, setBehavior] = useState(5);
  const [timeliness, setTimeliness] = useState(5);
  const [comments, setComments] = useState('');

  const { data: requests } = useQuery({
    queryKey: ['delivered-for-feedback'],
    queryFn: async () => {
      const res = await api.get<ApiResponse<PageResponse<ServiceRequest>>>('/service-requests?status=DELIVERED&size=50');
      return res.data.data.content.filter((r) => !r.hasFeedback);
    },
  });

  const { data: reviews, isLoading } = useQuery({
    queryKey: ['my-feedback'],
    queryFn: async () => {
      const res = await api.get<ApiResponse<PageResponse<Feedback>>>('/feedback?size=50');
      return res.data.data.content;
    },
  });

  const submitMutation = useMutation({
    mutationFn: () =>
      api.post('/feedback', {
        serviceRequestId: Number(selectedSr || requests?.[0]?.id),
        overallRating: overall,
        serviceQualityRating: quality,
        staffBehaviorRating: behavior,
        timelinessRating: timeliness,
        comments,
      }),
    onSuccess: () => {
      toast.success('Thank you for rating your service!');
      setComments('');
      setSelectedSr('');
      qc.invalidateQueries({ queryKey: ['my-feedback'] });
      qc.invalidateQueries({ queryKey: ['delivered-for-feedback'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const StarPicker = ({ label, value, onChange }: { label: string; value: number; onChange: (n: number) => void }) => (
    <div className="flex items-center justify-between gap-2">
      <span className="text-xs font-medium text-slate-600">{label}</span>
      <div className="flex gap-1">
        {[1, 2, 3, 4, 5].map((n) => (
          <button key={n} type="button" onClick={() => onChange(n)} className="p-0.5">
            <Star className={`h-4 w-4 ${n <= value ? 'fill-amber-400 text-amber-400' : 'text-slate-300'}`} />
          </button>
        ))}
      </div>
    </div>
  );

  return (
    <div>
      <PageHeader title="Feedback & Ratings" description="Share ratings for delivered services to help us improve workshop quality." />

      <div className="grid gap-6 lg:grid-cols-2">
        <div className="card p-6">
          <h2 className="mb-4 text-base font-bold text-[#0F172A]">Submit Feedback</h2>
          {!requests || requests.length === 0 ? (
            <p className="text-sm text-slate-500">All delivered services have already been reviewed, or no deliveries yet.</p>
          ) : (
            <div className="space-y-4">
              <div>
                <label className="label">Delivered Service</label>
                <select
                  className="input"
                  value={selectedSr || requests[0]?.id}
                  onChange={(e) => setSelectedSr(e.target.value)}
                >
                  {requests.map((r) => (
                    <option key={r.id} value={r.id}>
                      {r.requestNumber} — {r.vehicleRegistration} ({r.serviceTypeName})
                    </option>
                  ))}
                </select>
              </div>
              <div className="space-y-2 rounded-lg bg-slate-50 p-3">
                <StarPicker label="Overall Experience" value={overall} onChange={setOverall} />
                <StarPicker label="Service Quality" value={quality} onChange={setQuality} />
                <StarPicker label="Staff Behavior" value={behavior} onChange={setBehavior} />
                <StarPicker label="Timeliness" value={timeliness} onChange={setTimeliness} />
              </div>
              <div>
                <label className="label">Comments</label>
                <textarea
                  rows={3}
                  className="input"
                  placeholder="Share what went well or what could improve..."
                  value={comments}
                  onChange={(e) => setComments(e.target.value)}
                />
              </div>
              <button
                type="button"
                className="btn-primary w-full"
                disabled={submitMutation.isPending}
                onClick={() => submitMutation.mutate()}
              >
                Submit Review
              </button>
            </div>
          )}
        </div>

        <div className="space-y-3">
          <h2 className="text-base font-bold text-[#0F172A]">My Submitted Reviews</h2>
          {isLoading ? (
            <SkeletonRows rows={2} />
          ) : !reviews || reviews.length === 0 ? (
            <EmptyState icon={Star} title="No reviews yet" description="Your submitted service ratings will appear here." />
          ) : (
            reviews.map((f) => (
              <div key={f.id} className="card p-4">
                <div className="flex items-center justify-between">
                  <span className="font-mono text-xs font-bold text-[#2563EB]">{f.requestNumber}</span>
                  <div className="flex items-center gap-0.5 text-amber-500 font-bold text-xs">
                    <Star className="h-3.5 w-3.5 fill-amber-400" /> {f.overallRating}/5
                  </div>
                </div>
                <p className="mt-1 text-xs text-slate-500">{f.vehicleLabel} ({f.vehicleRegistration})</p>
                {f.comments && <p className="mt-2 text-sm text-slate-700">{f.comments}</p>}
                <p className="mt-2 text-[11px] text-slate-400">{formatDateTime(f.createdAt)}</p>
              </div>
            ))
          )}
        </div>
      </div>
    </div>
  );
}
