// Create account: a name and an email, then the 6-digit code. Or Google or Microsoft.
import { EmailAuth } from '@/components/EmailAuth';

export default function SignUp() {
  return <EmailAuth mode="signUp" />;
}
