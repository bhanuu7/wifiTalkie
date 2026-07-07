import React, { useEffect, useState } from 'react';
import {
  View,
  Text,
  Pressable,
  StyleSheet,
  SafeAreaView,
  ScrollView,
  PermissionsAndroid,
  Platform,
  Alert,
} from 'react-native';
import StatusCard from '../components/StatusCard';
import PeerList from '../components/PeerList';
import { WifiDirect, Peer } from '../native/WifiDirect';
import {
  areWifiDirectPermissionsGranted,
  getRequiredWifiDirectPermissions,
} from '../native/wifiPermissions';

export async function requestWifiDirectPermissions(): Promise<boolean> {
  console.log('request wiif direct permission=================+>');
  if (Platform.OS !== 'android') {
    console.log('Not Android');
    return false;
  }

  try {
    console.log('Platform.Version =', Platform.Version);

    if (Platform.Version >= 33) {
      const alreadyGranted = await PermissionsAndroid.check(
        PermissionsAndroid.PERMISSIONS.NEARBY_WIFI_DEVICES,
      );
      console.log('NEARBY already granted =', alreadyGranted);

      const result = await PermissionsAndroid.request(
        PermissionsAndroid.PERMISSIONS.NEARBY_WIFI_DEVICES,
        {
          title: 'Nearby Wi‑Fi devices permission',
          message:
            'This app needs permission to find and connect to nearby walkie-talkie devices.',
          buttonPositive: 'Allow',
          buttonNegative: 'Cancel',
        },
      );

      console.log('NEARBY request result =', result);
      return result === PermissionsAndroid.RESULTS.GRANTED;
    }

    const alreadyGranted = await PermissionsAndroid.check(
      PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION,
    );
    console.log('LOCATION already granted =', alreadyGranted);

    const result = await PermissionsAndroid.request(
      PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION,
      {
        title: 'Location permission',
        message:
          'This app needs location permission to discover nearby Wi‑Fi Direct devices.',
        buttonPositive: 'Allow',
        buttonNegative: 'Cancel',
      },
    );

    console.log('LOCATION request result =', result);
    return result === PermissionsAndroid.RESULTS.GRANTED;
  } catch (error) {
    console.error('requestWifiDirectPermissions error', error);
    return false;
  }
}

export default function HomeScreen() {
  const [status, setStatus] = useState('Idle');
  const [role, setRole] = useState('None');
  const [connectedDevice, setConnectedDevice] = useState('Not connected');
  const [peers, setPeers] = useState<Peer[]>([]);

  useEffect(() => {
    const sub = WifiDirect.addStateListener(event => {
      if (event.statusMessage) setStatus(event.statusMessage);
      if (event.role) setRole(event.role);
      if (event.connectedDeviceName)
        setConnectedDevice(event.connectedDeviceName);
      if (event.peers) setPeers(event.peers);
    });

    return () => sub.remove();
  }, []);

  const handleHostSession = async () => {
    console.log('handle host sesions clicked');
    const granted = await requestWifiDirectPermissions();
    if (!granted) {
      Alert.alert(
        'Permission required',
        'Please allow permission to use Wi-Fi Direct features.',
      );
      return;
    }

    try {
      await WifiDirect.hostSession();
    } catch (error) {
      console.error('Host session error:', error);
    }
  };

  const handleJoinFriend = async () => {
    const granted = await requestWifiDirectPermissions();

    if (!granted) {
      Alert.alert(
        'Permission required',
        'Please allow permission to discover nearby devices.',
      );
      return;
    }

    try {
      await WifiDirect.discoverPeers();
    } catch (error) {
      console.error('Discover peers error:', error);
    }
  };

  const handleConnectToPeer = async (deviceAddress: string) => {
    const granted = await requestWifiDirectPermissions();

    if (!granted) {
      Alert.alert(
        'Permission required',
        'Please allow permission before connecting to a friend.',
      );
      return;
    }

    try {
      await WifiDirect.connectToPeer(deviceAddress);
    } catch (error) {
      console.error('Connect peer error:', error);
    }
  };

  const handleDisconnect = async () => {
    try {
      await WifiDirect.disconnect();
    } catch (error) {
      console.error('Disconnect error:', error);
    }
  };

  return (
    <SafeAreaView style={styles.safe}>
      <ScrollView contentContainerStyle={styles.container}>
        <Text style={styles.heading}>Walkie Talkie</Text>

        <StatusCard title="Status" value={status} />
        <StatusCard title="Role" value={role} />
        <StatusCard title="Connected device" value={connectedDevice} />

        <Pressable style={styles.primaryButton} onPress={handleHostSession}>
          <Text style={styles.primaryText}>Host session</Text>
        </Pressable>

        <Pressable style={styles.secondaryButton} onPress={handleJoinFriend}>
          <Text style={styles.secondaryText}>Join friend</Text>
        </Pressable>

        <Pressable style={styles.disconnectButton} onPress={handleDisconnect}>
          <Text style={styles.disconnectText}>Disconnect</Text>
        </Pressable>

        <Text style={styles.sectionTitle}>Nearby devices</Text>
        <PeerList peers={peers} onSelect={handleConnectToPeer} />
      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safe: { flex: 1, backgroundColor: '#030712' },
  container: { padding: 16 },
  heading: {
    fontSize: 28,
    fontWeight: '700',
    color: 'white',
    marginBottom: 16,
  },
  sectionTitle: {
    fontSize: 18,
    fontWeight: '700',
    color: 'white',
    marginTop: 20,
    marginBottom: 12,
  },
  primaryButton: {
    backgroundColor: '#22c55e',
    padding: 14,
    borderRadius: 12,
    marginBottom: 12,
    alignItems: 'center',
  },
  primaryText: { color: '#052e16', fontSize: 16, fontWeight: '700' },
  secondaryButton: {
    backgroundColor: '#2563eb',
    padding: 14,
    borderRadius: 12,
    marginBottom: 12,
    alignItems: 'center',
  },
  secondaryText: { color: 'white', fontSize: 16, fontWeight: '700' },
  disconnectButton: {
    backgroundColor: '#374151',
    padding: 14,
    borderRadius: 12,
    alignItems: 'center',
  },
  disconnectText: { color: 'white', fontSize: 16, fontWeight: '700' },
});
