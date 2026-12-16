export interface AuthToken {
  accessToken: string;
  tokenType: 'Bearer';
  expiresAt: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest extends LoginRequest {
  fullName: string;
}

export interface RegisterResponse {
  id: number;
  fullName: string;
  email: string;
  role: string;
  createdAt: string;
}

export interface EmailActionRequest {
  token: string;
}

export interface ForgotPasswordRequest {
  email: string;
}

export interface ResetPasswordRequest extends EmailActionRequest {
  password: string;
}
