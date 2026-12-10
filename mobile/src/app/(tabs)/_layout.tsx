// The five tabs along the bottom. Each file in this (tabs) folder is one tab; the brackets mean the
// folder name isn't part of the address, so (tabs)/me.tsx is still "/me".

import { Tabs } from 'expo-router';
import { Icon, type IconName } from '@/components/Icon';
import { fonts, useColours } from '@/theme';

const tabs: { name: string; title: string; icon: IconName }[] = [
  { name: 'index', title: 'Home', icon: 'home' },
  { name: 'institutions', title: 'Find', icon: 'search' },
  { name: 'scan', title: 'Scan', icon: 'scan' },
  { name: 'me', title: 'Activity', icon: 'activity' },
  { name: 'account', title: 'Account', icon: 'account' },
];

export default function TabsLayout() {
  const c = useColours();
  return (
    <Tabs
      screenOptions={{
        headerShown: false,
        tabBarActiveTintColor: c.primary,
        tabBarInactiveTintColor: c.textSecondary,
        tabBarStyle: { backgroundColor: c.card, borderTopColor: c.border },
        tabBarLabelStyle: { fontFamily: fonts.medium, fontSize: 11 },
      }}
    >
      {tabs.map((tab) => (
        <Tabs.Screen
          key={tab.name}
          name={tab.name}
          options={{
            title: tab.title,
            tabBarIcon: ({ color }) => <Icon name={tab.icon} size={24} color={String(color)} />,
          }}
        />
      ))}
    </Tabs>
  );
}
