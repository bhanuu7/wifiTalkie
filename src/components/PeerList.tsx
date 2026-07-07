import React from 'react';
import { FlatList, Pressable, Text, View, StyleSheet } from 'react-native';
import { Peer } from '../native/WifiDirect';

export default function PeerList({
  peers,
  onSelect,
}: {
  peers: Peer[];
  onSelect: (deviceAddress: string) => void;
}) {
  return (
    <FlatList
      data={peers}
      keyExtractor={item => item.deviceAddress}
      renderItem={({ item }) => (
        <Pressable
          style={styles.item}
          onPress={() => onSelect(item.deviceAddress)}
        >
          <View>
            <Text style={styles.name}>
              {item.deviceName || 'Unknown device'}
            </Text>
            <Text style={styles.address}>{item.deviceAddress}</Text>
          </View>
          <Text style={styles.action}>Connect</Text>
        </Pressable>
      )}
      ListEmptyComponent={
        <Text style={styles.empty}>No nearby friends found</Text>
      }
    />
  );
}

const styles = StyleSheet.create({
  item: {
    backgroundColor: '#111827',
    padding: 14,
    borderRadius: 12,
    marginBottom: 10,
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  name: { color: 'white', fontSize: 16, fontWeight: '600' },
  address: { color: '#9ca3af', fontSize: 12, marginTop: 4 },
  action: { color: '#22c55e', fontWeight: '700' },
  empty: { color: '#9ca3af', marginTop: 20 },
});
