import { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { CalendarCheck, Car, Check, CheckCircle2, Clock, Loader2, Wrench } from 'lucide-react';
import { toast } from 'sonner';
import { api, getApiError } from '../../api/client';
import { PageHeader, SkeletonRows } from '../../components/ui';
import type { ApiResponse, AvailableSlot, PageResponse, ServiceType, Vehicle } from '../../types';
import { formatCurrency } from '../../utils/format';

const STEPS = ['Select Vehicle', 'Select Service', 'Date & Slot', 'Issues & Notes', 'Review & Confirm'];

export function BookServicePage() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const qc = useQueryClient();

  const tomorrow = new Date(Date.now() + 86400000).toISOString().split('T')[0];

  const [step, setStep] = useState(0);
  const [vehicleId, setVehicleId] = useState<number | null>(params.get('vehicleId') ? Number(params.get('vehicleId')) : null);
  const [serviceTypeId, setServiceTypeId] = useState<number | null>(params.get('serviceTypeId') ? Number(params.get('serviceTypeId')) : null);
  const [date, setDate] = useState(tomorrow);
  const [startTime, setStartTime] = useState('');
  const [issueDescription, setIssueDescription] = useState('');
  const [additionalRequirements, setAdditionalRequirements] = useState('');

  const { data: vehicles, isLoading: vLoading } = useQuery({
    queryKey: ['vehicles-active'],
    queryFn: async () => {
      const res = await api.get<ApiResponse<PageResponse<Vehicle>>>('/vehicles?size=50');
      return res.data.data.content;
    },
  });

  const { data: serviceTypes, isLoading: stLoading } = useQuery({
    queryKey: ['service-types'],
    queryFn: async () => {
      const res = await api.get<ApiResponse<ServiceType[]>>('/service-types?activeOnly=true');
      return res.data.data;
    },
  });

  const { data: slots, isLoading: slotsLoading } = useQuery({
    queryKey: ['slots', date],
    queryFn: async () => {
      const res = await api.get<ApiResponse<AvailableSlot[]>>(`/appointments/available-slots?date=${date}`);
      return res.data.data;
    },
    enabled: !!date,
  });

  const bookMutation = useMutation({
    mutationFn: () =>
      api.post('/appointments', {
        vehicleId,
        serviceTypeId,
        appointmentDate: date,
        startTime,
        issueDescription,
        additionalRequirements,
      }),
    onSuccess: () => {
      toast.success('Appointment booked! Waiting for advisor confirmation.');
      qc.invalidateQueries({ queryKey: ['appointments'] });
      qc.invalidateQueries({ queryKey: ['customer-dashboard'] });
      navigate('/customer/appointments');
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const selectedVehicle = vehicles?.find((v) => v.id === vehicleId);
  const selectedService = serviceTypes?.find((s) => s.id === serviceTypeId);

  const canNext = () => {
    if (step === 0) return !!vehicleId;
    if (step === 1) return !!serviceTypeId;
    if (step === 2) return !!date && !!startTime;
    return true;
  };

  return (
    <div>
      <PageHeader
        title="Book Service Appointment"
        description="Complete the 5-step wizard to reserve a capacity-verified service slot."
      />

      {/* Stepper */}
      <div className="mb-6 grid grid-cols-5 gap-2">
        {STEPS.map((label, i) => {
          const active = i === step;
          const done = i < step;
          return (
            <button
              key={label}
              type="button"
              onClick={() => i < step && setStep(i)}
              className={`rounded-lg border p-2.5 text-left text-xs transition ${
                active
                  ? 'border-[#2563EB] bg-blue-50 text-[#2563EB] font-semibold'
                  : done
                  ? 'border-emerald-200 bg-emerald-50 text-emerald-700'
                  : 'border-slate-200 bg-white text-slate-400'
              }`}
            >
              <div className="flex items-center gap-1.5">
                {done ? <Check className="h-3.5 w-3.5" /> : <span className="font-bold">{i + 1}.</span>}
                <span className="hidden sm:inline truncate">{label}</span>
              </div>
            </button>
          );
        })}
      </div>

      <div className="card p-6">
        {step === 0 && (
          <div>
            <h2 className="mb-4 text-base font-bold text-[#0F172A] flex items-center gap-2">
              <Car className="h-5 w-5 text-[#2563EB]" /> Choose Registered Vehicle
            </h2>
            {vLoading ? (
              <SkeletonRows rows={2} />
            ) : !vehicles || vehicles.length === 0 ? (
              <p className="text-sm text-slate-500">Please register a vehicle first from My Vehicles.</p>
            ) : (
              <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
                {vehicles.map((v) => (
                  <button
                    key={v.id}
                    type="button"
                    onClick={() => setVehicleId(v.id)}
                    className={`rounded-xl border p-4 text-left transition ${
                      vehicleId === v.id
                        ? 'border-[#2563EB] bg-blue-50 ring-2 ring-blue-100'
                        : 'border-slate-200 hover:border-slate-300'
                    }`}
                  >
                    <p className="font-bold text-[#0F172A]">{v.manufacturer} {v.model}</p>
                    <p className="font-mono text-xs text-[#2563EB]">{v.registrationNumber}</p>
                    <p className="mt-1 text-xs text-slate-500">{v.odometerReading.toLocaleString()} km · {v.fuelType}</p>
                  </button>
                ))}
              </div>
            )}
          </div>
        )}

        {step === 1 && (
          <div>
            <h2 className="mb-4 text-base font-bold text-[#0F172A] flex items-center gap-2">
              <Wrench className="h-5 w-5 text-[#2563EB]" /> Choose Service Category
            </h2>
            {stLoading ? (
              <SkeletonRows rows={3} />
            ) : (
              <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
                {serviceTypes?.map((st) => (
                  <button
                    key={st.id}
                    type="button"
                    onClick={() => setServiceTypeId(st.id)}
                    className={`rounded-xl border p-4 text-left transition ${
                      serviceTypeId === st.id
                        ? 'border-[#2563EB] bg-blue-50 ring-2 ring-blue-100'
                        : 'border-slate-200 hover:border-slate-300'
                    }`}
                  >
                    <div className="flex items-start justify-between gap-2">
                      <p className="font-bold text-[#0F172A]">{st.name}</p>
                      <span className="text-xs font-semibold text-[#2563EB]">{formatCurrency(st.basePrice)}</span>
                    </div>
                    <p className="mt-1 text-xs text-slate-500">{st.description}</p>
                    <p className="mt-2 inline-flex items-center gap-1 text-[11px] text-slate-400">
                      <Clock className="h-3 w-3" /> ~{st.estimatedDurationMinutes} mins
                    </p>
                  </button>
                ))}
              </div>
            )}
          </div>
        )}

        {step === 2 && (
          <div className="space-y-4">
            <h2 className="text-base font-bold text-[#0F172A] flex items-center gap-2">
              <CalendarCheck className="h-5 w-5 text-[#2563EB]" /> Select Appointment Date & Slot
            </h2>
            <div className="max-w-xs">
              <label className="label">Preferred Date</label>
              <input
                type="date"
                className="input"
                min={new Date().toISOString().split('T')[0]}
                value={date}
                onChange={(e) => {
                  setDate(e.target.value);
                  setStartTime('');
                }}
              />
            </div>
            {slotsLoading ? (
              <SkeletonRows rows={2} />
            ) : (
              <div className="grid gap-2.5 sm:grid-cols-3 md:grid-cols-5">
                {slots?.map((slot) => (
                  <button
                    key={slot.id}
                    type="button"
                    disabled={!slot.available}
                    onClick={() => setStartTime(slot.startTime)}
                    className={`rounded-lg border p-3 text-center text-xs transition ${
                      !slot.available
                        ? 'cursor-not-allowed border-slate-100 bg-slate-50 text-slate-400'
                        : startTime === slot.startTime
                        ? 'border-[#2563EB] bg-[#2563EB] text-white font-semibold'
                        : 'border-slate-200 hover:border-blue-400 text-slate-800'
                    }`}
                  >
                    <div>{slot.startTime.slice(0, 5)} – {slot.endTime.slice(0, 5)}</div>
                    <div className={`mt-1 text-[10px] ${startTime === slot.startTime ? 'text-blue-100' : 'text-slate-400'}`}>
                      {slot.available ? `${slot.remainingCapacity} left` : 'Full / Closed'}
                    </div>
                  </button>
                ))}
              </div>
            )}
          </div>
        )}

        {step === 3 && (
          <div className="space-y-4 max-w-2xl">
            <h2 className="text-base font-bold text-[#0F172A]">Describe Vehicle Issues & Requirements</h2>
            <div>
              <label className="label">Issues / Symptoms</label>
              <textarea
                rows={4}
                className="input"
                placeholder="Describe any unusual noises, warning lights, brake squeak, AC issues..."
                value={issueDescription}
                onChange={(e) => setIssueDescription(e.target.value)}
              />
            </div>
            <div>
              <label className="label">Additional Requirements (Optional)</label>
              <textarea
                rows={2}
                className="input"
                placeholder="Pickup note, cabin sanitization, preferred contact time..."
                value={additionalRequirements}
                onChange={(e) => setAdditionalRequirements(e.target.value)}
              />
            </div>
          </div>
        )}

        {step === 4 && (
          <div className="space-y-4 max-w-xl">
            <h2 className="text-base font-bold text-[#0F172A] flex items-center gap-2">
              <CheckCircle2 className="h-5 w-5 text-emerald-600" /> Review & Confirm Booking
            </h2>
            <div className="rounded-xl border border-slate-200 bg-slate-50 p-4 space-y-2 text-sm">
              <div className="flex justify-between"><span className="text-slate-500">Vehicle</span><strong>{selectedVehicle?.manufacturer} {selectedVehicle?.model} ({selectedVehicle?.registrationNumber})</strong></div>
              <div className="flex justify-between"><span className="text-slate-500">Service</span><strong>{selectedService?.name}</strong></div>
              <div className="flex justify-between"><span className="text-slate-500">Base Labor Price</span><strong>{formatCurrency(selectedService?.basePrice)}</strong></div>
              <div className="flex justify-between"><span className="text-slate-500">Date & Time</span><strong>{date} · {startTime.slice(0, 5)}</strong></div>
              {issueDescription && (
                <div className="border-t border-slate-200 pt-2">
                  <span className="text-xs font-semibold text-slate-500">Issues Described</span>
                  <p className="mt-0.5 text-slate-700">{issueDescription}</p>
                </div>
              )}
            </div>
          </div>
        )}

        <div className="mt-6 flex items-center justify-between border-t border-slate-100 pt-4">
          <button
            type="button"
            className="btn-secondary"
            disabled={step === 0}
            onClick={() => setStep((s) => Math.max(0, s - 1))}
          >
            Back
          </button>
          {step < 4 ? (
            <button
              type="button"
              className="btn-primary"
              disabled={!canNext()}
              onClick={() => setStep((s) => s + 1)}
            >
              Continue
            </button>
          ) : (
            <button
              type="button"
              className="btn-primary"
              disabled={bookMutation.isPending}
              onClick={() => bookMutation.mutate()}
            >
              {bookMutation.isPending && <Loader2 className="h-4 w-4 animate-spin" />}
              Confirm Appointment
            </button>
          )}
        </div>
      </div>
    </div>
  );
}
