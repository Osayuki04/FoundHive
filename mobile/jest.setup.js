// Reanimated runs animations on a phone's UI thread. Tests have no phone, and jest-expo resolves
// Reanimated's native files, so its own mock still tries to start the native module. This small
// stand-in covers the parts the app uses: animations finish at once and components render as usual.

jest.mock('react-native-reanimated', () => {
  const RN = jest.requireActual('react-native');

  // FadeInDown.duration(280).delay(40)... : every builder method returns the same builder.
  const builder = new Proxy({}, { get: () => () => builder });

  const sharedValue = (initial) => {
    let current = initial;
    return {
      get value() {
        return current;
      },
      set value(next) {
        current = next;
      },
      get: () => current,
      set: (next) => {
        current = typeof next === 'function' ? next(current) : next;
      },
    };
  };

  const Animated = {
    View: RN.View,
    Text: RN.Text,
    Image: RN.Image,
    ScrollView: RN.ScrollView,
    FlatList: RN.FlatList,
    createAnimatedComponent: (component) => component,
  };

  return {
    __esModule: true,
    default: Animated,
    ...Animated,
    FadeIn: builder,
    FadeInDown: builder,
    ZoomIn: builder,
    ReduceMotion: { System: 'system', Always: 'always', Never: 'never' },
    Extrapolation: { CLAMP: 'clamp', EXTEND: 'extend', IDENTITY: 'identity' },
    Easing: new Proxy({}, { get: () => () => () => 0 }),
    useSharedValue: (initial) => sharedValue(initial),
    useAnimatedStyle: (build) => build(),
    useAnimatedScrollHandler: () => () => {},
    withTiming: (to) => to,
    withSpring: (to) => to,
    withRepeat: (animation) => animation,
    withSequence: (...steps) => steps[steps.length - 1],
    interpolate: (_value, _input, output) => output[0],
  };
});
