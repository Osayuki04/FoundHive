// Lesson 14: the shapes the server sends us. They copy the Java records in backend/.../dto.
// TypeScript checks we only use fields that really exist, like Java does.

export type Category =
  | 'ELECTRONICS' | 'CLOTHING' | 'DOCUMENT' | 'BAG' | 'ACCESSORY' | 'JEWELLERY' | 'KEYS' | 'OTHER';

export const CATEGORIES: Category[] = [
  'ELECTRONICS', 'CLOTHING', 'DOCUMENT', 'BAG', 'ACCESSORY', 'JEWELLERY', 'KEYS', 'OTHER',
];

export type ItemStatus = 'HELD' | 'OVERDUE' | 'CLAIMED' | 'RETURNED' | 'DISPOSED' | 'DONATED' | 'HANDED_TO_POLICE';
export type ClaimStatus = 'SUBMITTED' | 'APPROVED' | 'REJECTED' | 'WITHDRAWN' | 'COLLECTED' | 'EXPIRED';

/** One page of a long list (PageResponse.java). */
export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

/** What anyone may see (PublicItemResponse.java). */
export interface PublicItem {
  id: string;
  category: Category;
  name: string;
  description: string | null;
  dateFound: string;
  building: string | null;
  photoUrl: string | null;
}

/** One institution in the public directory (PublicInstitutionResponse.java). */
export interface PublicInstitution {
  name: string;
  publicCode: string;
  itemsInTheBox: number;
}

export interface PublicBox {
  institutionName: string;
  itemsInTheBox: number;
  /** Wallets, cards, IDs and phones kept off the list: describe yours to find out. */
  privateItems: number;
  /** Where items were found, for the "where" filter. */
  places: string[];
}

export interface TokenResponse {
  accessToken: string;
  refreshToken: string;
  expiresInSeconds: number;
}

export interface MyClaim {
  id: string;
  institutionName: string;
  boxCode: string;
  itemName: string;
  status: ClaimStatus;
  decisionReason: string | null;
  pickupBy: string | null;
  createdAt: string;
}

export interface PickupCode {
  code: string;
  pickupBy: string;
}

export interface LostReport {
  id: string;
  category: Category;
  description: string;
  dateLost: string;
  whereLost: string | null;
  status: 'OPEN' | 'CLOSED';
  createdAt: string;
  possibleMatches: PublicItem[];
}

/** What staff see (ItemResponse.java): everything, including the private notebook. */
export interface StaffItem {
  id: string;
  category: Category;
  name: string;
  description: string | null;
  privateDetails: string | null;
  dateFound: string;
  dueDate: string;
  overdue: boolean;
  status: ItemStatus;
  statusNote: string | null;
  building: string | null;
  room: string | null;
  photoUrl: string | null;
  photoPublic: boolean;
  /** Kept off the public list. Documents always are. */
  hidden: boolean;
  /** The desk people collect it from, and exactly where it is ("Drawer 2"). */
  deskId: string | null;
  storedAt: string | null;
  version: number;
}

export interface Me {
  id: string;
  email: string;
  displayName: string;
  role: 'OWNER' | 'STAFF';
  institution: { name: string; slug: string; publicCode: string; boxLink: string };
}

export interface ClaimSummary {
  id: string;
  itemId: string;
  itemName: string;
  claimantEmail: string;
  fullName: string;
  status: ClaimStatus;
  contested: boolean;
  createdAt: string;
  version: number;
}

export interface ClaimDetail {
  id: string;
  version: number;
  status: ClaimStatus;
  claimantEmail: string;
  fullName: string;
  phone: string | null;
  description: string;
  dateLost: string | null;
  whereLost: string | null;
  createdAt: string;
  item: StaffItem;
  otherOpenClaims: number;
  reportsBeforeItWasFound: { id: string; description: string; dateLost: string }[];
  earlierRejections: number;
  decisionReason: string | null;
  pickupBy: string | null;
}

/** Someone who works at the institution (StaffResponse.java). */
export interface StaffMember {
  id: string;
  email: string;
  displayName: string;
  role: 'OWNER' | 'STAFF';
  active: boolean;
  version: number;
}

/** An invitation an owner sent (InvitationResponse.java). */
export interface Invitation {
  id: string;
  email: string;
  role: 'OWNER' | 'STAFF';
  expiresAt: string;
  pending: boolean;
}

/** A place where items are kept and handed back (DeskResponse.java). */
export interface Desk {
  id: string;
  name: string;
  openingHours: string | null;
  version: number;
}

/** What POST /api/v1/signup answers (SignupResponse.java). */
export interface SignupResult {
  institution: { name: string; slug: string; publicCode: string; boxLink: string };
  email: string;
  message: string;
}

/** A plain "done" answer (MessageResponse.java). */
export interface Message {
  message: string;
}

/** "I found something here", as staff see it (FoundReportResponse.java). */
export interface FoundReport {
  id: string;
  category: Category;
  description: string;
  dateFound: string;
  whereFound: string | null;
  handedIn: boolean;
  status: 'OPEN' | 'LOGGED' | 'DISMISSED';
  createdAt: string;
  /** The finder's email, so staff can get in touch. Null once they delete their account. */
  email: string | null;
  version: number;
}

/** An open lost report that looks like an item, with the person's email (StaffLostReportResponse.java). */
export interface PossibleOwner {
  id: string;
  email: string | null;
  category: Category;
  description: string;
  dateLost: string;
  whereLost: string | null;
  status: 'OPEN' | 'CLOSED';
  createdAt: string;
}
