export interface Visit {
  id: string;
  title: string;
  description: string;
  startsAt: string;
  availablePlaces: number;
}

export interface Booking {
  reference: string;
  visitId: string;
  visitTitle: string;
  startsAt: string;
  participantCount: number;
  createdAt: string;
}

export interface CreateBookingRequest {
  visitId: string;
  participantCount: number;
  email: string;
  phone: string;
}
