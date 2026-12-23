// The tabs, in a floating rounded bar above the bottom edge, with your own face as the Profile tab.
// Each file in this (tabs) folder is one tab; the brackets keep the folder name out of the address.

import { View } from 'react-native';
import { Tabs } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { useSession } from '@/auth/session';
import { Avatar } from '@/components/Avatar';
import { Icon, type IconName } from '@/components/Icon';
import { fonts, TAB_BAR_HEIGHT, tabBarBottom, useColours } from '@/theme';

const tabs: { name: string; title: string; icon: IconName }[] = [
  { name: 'index', title: 'Home', icon: 'home' },
  { name: 'institutions', title: 'Search', icon: 'search' },
  { name: 'scan', title: 'Scan', icon: 'scan' },
  { name: 'me', title: 'Claims', icon: 'ticket' },
  { name: 'account', title: 'Profile', icon: 'account' },
];

export default function TabsLayout() {
  const c = useColours();
  const insets = useSafeAreaInsets();
  const session = useSession();
  return (
    <Tabs
      safeAreaInsets={{ bottom: 0 }}
      screenOptions={{
        headerShown: false,
        tabBarActiveTintColor: c.selected,
        tabBarInactiveTintColor: c.textTertiary,
        tabBarStyle: {
          position: 'absolute',
          bottom: tabBarBottom(insets.bottom),
          marginHorizontal: 16,
          height: TAB_BAR_HEIGHT,
          paddingTop: 8,
          paddingBottom: 8,
          borderRadius: TAB_BAR_HEIGHT / 2,
          borderTopWidth: 0,
          borderWidth: 1,
          borderColor: c.border,
          backgroundColor: c.tabBar,
          shadowColor: '#08090C',
          shadowOpacity: c.scheme === 'dark' ? 0 : 0.1,
          shadowRadius: 20,
          shadowOffset: { width: 0, height: 8 },
          elevation: 8,
        },
        tabBarLabelStyle: { fontFamily: fonts.semibold, fontSize: 11 },
      }}
    >
      {tabs.map((tab) => (
        <Tabs.Screen
          key={tab.name}
          name={tab.name}
          options={{
            title: tab.title,
            tabBarIcon: ({ color, focused }) =>
              tab.name === 'account' && session ? (
                <View style={{ borderRadius: 14, borderWidth: 2, borderColor: focused ? c.selected : 'transparent' }}>
                  <Avatar session={session} size={22} />
                </View>
              ) : (
                <Icon name={tab.icon} size={22} color={String(color)} />
              ),
          }}
        />
      ))}
    </Tabs>
  );
}
