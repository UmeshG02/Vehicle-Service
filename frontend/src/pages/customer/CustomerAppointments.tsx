import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Calendar, CalendarCheck, XCircle, RefreshCw } from 'lucide-react';
import { Link } from 'react-router-dom';
import { toast } from 'sonner';
import { api, getApiError } from '../../api/client';
import { ConfirmDialog, EmptyState, Modal, PageHeader, SkeletonRows, StatusBadge } from '../../components/ui';
import type { ApiResponse, Appointment, AvailableSlot, PageResponse } from '../../types';
import { formatDate } from '../../utils/format';

export function CustomerAppointments() {
  const qc = useQueryClient();
  const [statusFilter, setStatusFilter] = useState('');
  const [cancelTarget, setCancelTarget] = useState<Appointment | null>(null);
  const [rescheduleTarget, setRescheduleTarget] = useState<Appointment | null>(null);
  const [newDate, setNewDate] = useState(new Date(Date.now() + 86400000).toISOString().split('T')[0]);
  const [newTime, setNewTime] = useState('');

  const { data, isLoading } = useQuery({
    queryKey: ['appointments', statusFilter],
    queryFn: async () => {
      const qs = new URLSearchParams({ size: '50' });
      if (statusFilter) qs.set('status', statusFilter);
      const res = await api.get<ApiResponse<PageResponse<Appointment>>>(`/appointments?${qs.toString()}`);
      return res.data.data.content;
    },
  });

  const { data: slots } = useQuery({
    queryKey: ['reschedule-slots', newDate],
    queryFn: async () => {
      const res = await api.get<ApiResponse<AvailableSlot[]>>(`/appointments/available-slots?date=${newDate}`);
      return res.data.data;
    },
    enabled: !!rescheduleTarget && !!newDate,
  });

  const cancelMutation = useMutation({
    mutationFn: (id: number) => api.patch(`/appointments/${id}/cancel`, { remarks: 'Cancelled by customer' }),
    onSuccess: () => {
      toast.success('Appointment cancelled');
      qc.invalidateQueries({ queryKey: ['appointments'] });
      setCancelTarget(null);
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const rescheduleMutation = useMutation({
    mutationFn: () =>
      api.patch(`/appointments/${rescheduleTarget!.id}/reschedule`, {
        appointmentDate: newDate,
        startTime: newTime,
        remarks: 'Rescheduled by customer',
      }),
    onSuccess: () => {
      toast.success('Appointment rescheduled');
      qc.invalidateQueries({ queryKey: ['appointments'] });
      setRescheduleTarget(null);
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  return (
    <div>
      <PageHeader
        title="My Appointments"
        description="Track bookings, reschedule open slots, or cancel before check-in."
        actions={
          <Link to="/customer/book" className="btn-primary">
            <CalendarCheck className="h-4 w-4" /> New Booking
          </Link>
        }
      />

      <div className="mb-4 flex flex-wrap gap-2">
        {['', 'PENDING', 'CONFIRMED', 'CHECKED_IN', 'REJECTED', 'CANCELLED'].map((st) => (
          <button
            key={st || 'ALL'}
            type="button"
            onClick={() => setStatusFilter(st)}
            className={`rounded-full px-3 py-1 text-xs font-semibold border transition ${
              statusFilter === st
                ? 'border-[#2563EB] bg-[#2563EB] text-white'
                : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
            }`}
          >
            {st ? st.replace('_', ' ') : 'All'}
          </button>
        ))}
      </div>

      {isLoading ? (
        <SkeletonRows rows={4} />
      ) : !data || data.length === 0 ? (
        <EmptyState
          icon={Calendar}
          title="No appointments found"
          description="Book a service slot to get started with AutoCare360."
          action={<Link to="/customer/book" className="btn-primary">Book Service</Link>}
        />
      ) : (
        <div className="card overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">Booking Ref</th>
                <th className="px-4 py-3">Vehicle</th>
                <th className="px-4 py-3">Service</th>
                <th className="px-4 py-3">Schedule</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {data.map((a) => (
                <tr key={a.id} className="hover:bg-slate-50">
                  <td className="px-4 py-3 font-mono text-xs font-semibold">{a.bookingReference}</td>
                  <td className="px-4 py-3">
                    <div className="font-medium text-[#0F172A]">{a.vehicleLabel}</div>
                    <div className="text-xs text-slate-500">{a.vehicleRegistration}</div>
                  </td>
                  <td className="px-4 py-3">{a.serviceTypeName}</td>
                  <td className="px-4 py-3 text-xs">
                    <div className="font-medium">{formatDate(a.appointmentDate)}</div>
                    <div className="text-slate-500">{a.startTime.slice(0, 5)} – {a.endTime.slice(0, 5)}</div>
                  </td>
                  <td className="px-4 py-3">
                    <StatusBadge status={a.status} />
                    {a.rejectionReason && <p className="mt-1 text-[11px] text-red-600 max-w-xs">{a.rejectionReason}</p>}
                  </td>
                  <td className="px-4 py-3 text-right whitespace-nowrap space-x-2">
                    {a.serviceRequestId && (
                      <Link to={`/customer/track/${a.serviceRequestId}`} className="text-xs font-semibold text-[#2563EB] hover:underline">
                        Track Service
                      </Link>
                    )}
                    {(a.status === 'PENDING' || a.status === 'CONFIRMED') && (
                      <>
                        <button
                          type="button"
                          onClick={() => {
                            setRescheduleTarget(a);
                            setNewDate(a.appointmentDate);
                            setNewTime('');
                          }}
                          className="inline-flex items-center gap-1 rounded border border-slate-200 px-2 py-1 text-xs text-slate-700 hover:bg-slate-100"
                        >
                          <RefreshCw className="h-3 w-3" /> Reschedule
                        </button>
                        <button
                          type="button"
                          onClick={() => setCancelTarget(a)}
                          className="inline-flex items-center gap-1 rounded border border-red-200 px-2 py-1 text-xs text-red-600 hover:bg-red-50"
                        >
                          <XCircle className="h-3 w-3" /> Cancel
                        </button>
                      </>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <ConfirmDialog
        open={!!cancelTarget}
        title="Cancel Appointment?"
        description={`Cancel booking ${cancelTarget?.bookingReference}? Your reserved time slot will be released.`}
        confirmLabel="Cancel Booking"
        danger
        loading={cancelMutation.isPending}
        onCancel={() => setCancelTarget(null)}
        onConfirm={() => cancelTarget && cancelMutation.mutate(cancelTarget.id)}
      />

      <Modal
        open={!!rescheduleTarget}
        onClose={() => setRescheduleTarget(null)}
        title={`Reschedule ${rescheduleTarget?.bookingReference ?? ''}`}
      >
        <div className="space-y-4">
          <div>
            <label className="label">New Date</label>
            <input
              type="date"
              className="input"
              min={new Date().toISOString().split('T')[0]}
              value={newDate}
              onChange={(e) => {
                setNewDate(e.target.value);
                setNewTime('');
              }}
            />
          </div>
          <div className="grid grid-cols-3 gap-2">
            {slots?.map((s) => (
              <button
                key={s.id}
                type="button"
                disabled={!s.available}
                onClick={() => setNewTime(s.startTime)}
                className={`rounded-lg border p-2 text-xs ${
                  !s.available
                    ? 'bg-slate-50 text-slate-400 cursor-not-allowed'
                    : newTime === s.startTime
                    ? 'border-[#2563EB] bg-[#2563EB] text-white font-semibold'
                    : 'border-slate-200 hover:border-blue-400'
                }`}
              >
                {s.startTime.slice(0, 5)}
              </button>
            ))}
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" className="btn-secondary" onClick={() => setRescheduleTarget(null)}>Cancel</button>
            <button
              type="button"
              className="btn-primary"
              disabled={!newTime || rescheduleMutation.isPending}
              onClick={() => rescheduleMutation.mutate()}
            >
              Confirm New Slot
            </button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
