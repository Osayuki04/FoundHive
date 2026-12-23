// Lesson 15: draw a component without a phone and check what a person would see.
import { fireEvent, render, screen } from '@testing-library/react-native';
import { ItemCard, ItemTile } from '@/components/ItemCard';

const umbrella = {
  name: 'Black umbrella',
  category: 'OTHER' as const,
  description: 'Wooden handle',
  dateFound: '2026-12-02',
  building: 'Library',
  photoUrl: null,
};

it('shows the name, where it was found and the description', async () => {
  await render(<ItemCard item={umbrella} />);
  expect(screen.getByText('Black umbrella')).toBeTruthy();
  expect(screen.getByText(/Library/)).toBeTruthy();
  expect(screen.getByText('Wooden handle')).toBeTruthy();
});

it('can be tapped', async () => {
  const onPress = jest.fn();
  await render(<ItemCard item={umbrella} onPress={onPress} />);
  await fireEvent.press(screen.getByText('Black umbrella'));
  expect(onPress).toHaveBeenCalled();
});

// The server sends item categories as "Keys", not "KEYS". The box grid once crashed on that.
it('draws a tile whatever case the category arrives in', async () => {
  const keys = { ...umbrella, name: 'Car keys', category: 'Keys' as unknown as 'KEYS' };
  await render(<ItemTile item={keys} onPress={() => {}} />);
  expect(screen.getByText('Car keys')).toBeTruthy();
});
