// Sample content for the demos on the page. None of this is a real institution or a real item.

export type Category = 'Electronics' | 'Clothing' | 'Document' | 'Bag' | 'Accessory' | 'Jewellery' | 'Keys' | 'Other';

export interface SampleItem {
  id: string;
  name: string;
  category: Category;
  where: string;
  found: string;
}

export const SAMPLE_INSTITUTION = 'Riverside University Library';

export const SAMPLE_ITEMS: SampleItem[] = [
  { id: 'i1', name: 'Blue umbrella, wooden handle', category: 'Accessory', where: 'Level 2 study area', found: '2 Dec' },
  { id: 'i2', name: 'White earbuds in a charging case', category: 'Electronics', where: 'Silent room', found: '3 Dec' },
  { id: 'i3', name: 'Black padded jacket', category: 'Clothing', where: 'Café', found: '1 Dec' },
  { id: 'i4', name: 'Student ID card', category: 'Document', where: 'Entrance gates', found: '4 Dec' },
  { id: 'i5', name: 'House keys on a pink lanyard', category: 'Keys', where: 'Lockers', found: '4 Dec' },
  { id: 'i6', name: 'Brown leather wallet', category: 'Accessory', where: 'Ground floor desks', found: '29 Nov' },
  { id: 'i7', name: 'Steel water bottle, dented', category: 'Other', where: 'Group room 4', found: '30 Nov' },
  { id: 'i8', name: 'Reading glasses in a red case', category: 'Accessory', where: 'Periodicals', found: '5 Dec' },
  { id: 'i9', name: 'Grey laptop charger', category: 'Electronics', where: 'Level 3 sockets', found: '5 Dec' },
  { id: 'i10', name: 'Canvas tote bag', category: 'Bag', where: 'Returns trolley', found: '27 Nov' },
  { id: 'i11', name: 'Gold hoop earring', category: 'Jewellery', where: 'Toilets, level 1', found: '2 Dec' },
  { id: 'i12', name: 'Pink knitted scarf', category: 'Clothing', where: 'Reading room', found: '6 Dec' },
];

export const INSTITUTION_KINDS = [
  { value: 'UNIVERSITY', label: 'University' },
  { value: 'SCHOOL', label: 'School or college' },
  { value: 'LIBRARY', label: 'Library' },
  { value: 'GYM', label: 'Gym or leisure centre' },
  { value: 'HOTEL', label: 'Hotel' },
  { value: 'VENUE', label: 'Venue or stadium' },
  { value: 'TRANSPORT', label: 'Station or airport' },
  { value: 'OFFICE', label: 'Office' },
  { value: 'OTHER', label: 'Something else' },
] as const;

export type InstitutionKind = (typeof INSTITUTION_KINDS)[number]['value'];
