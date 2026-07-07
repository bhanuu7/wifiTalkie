import { NativeModules, NativeEventEmitter, Platform } from 'react-native';

const { WifiDirectModule } = NativeModules;

if (Platform.OS !== 'android') {
  throw new Error('WifiDirect works only on Android');
}

const emitter = new NativeEventEmitter(WifiDirectModule);

export type Peer = {
  deviceName: string;
  deviceAddress: string;
  status: number;
};

export const WifiDirect = {
  hostSession: (): Promise<string> => WifiDirectModule.hostSession(),
  discoverPeers: (): Promise<string> => WifiDirectModule.discoverPeers(),
  connectToPeer: (deviceAddress: string): Promise<string> =>
    WifiDirectModule.connectToPeer(deviceAddress),
  disconnect: (): Promise<string> => WifiDirectModule.disconnect(),
  addStateListener: (callback: (state: any) => void) =>
    emitter.addListener('WifiDirectState', callback),
};
