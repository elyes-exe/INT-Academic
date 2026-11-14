export type AccountRole = 'admin' | 'staff' | 'prof' | 'teacher' | 'student';
export type AccountStatus = 'pending' | 'verified' | 'rejected';

export type Account = {
  id: string;
  fullName: string;
  email: string;
  phone?: string;
  profilePicture?: string;
  className?: string;
  classId?: number;
  password?: string;
  role: AccountRole;
  status: AccountStatus;
  createdAt: string;
  verifiedAt?: string;
};
