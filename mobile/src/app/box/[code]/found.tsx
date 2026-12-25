// "I found something here": the same three questions as a lost report, plus "did you hand it in?".
// Staff see it in their found reports and add the thing to the box.

import { ReportFlow } from '@/components/ReportFlow';

export default function FoundScreen() {
  return <ReportFlow mode="found" />;
}
