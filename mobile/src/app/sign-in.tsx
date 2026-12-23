// Log in: just the email, then the 6-digit code. Or Google or Microsoft.
import { EmailAuth } from '@/components/EmailAuth';

export default function SignIn() {
  return <EmailAuth mode="logIn" />;
}
