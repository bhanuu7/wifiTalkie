import React from 'react';
import { View, Text, StyleSheet } from 'react-native';

export default function StatusCard({
  title,
  value,
}: {
  title: string;
  value: string;
}) {
  return (
    <View style={styles.card}>
      <Text style={styles.title}>{title}</Text>
      <Text style={styles.value}>{value}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  card: {
    padding: 16,
    borderRadius: 12,
    backgroundColor: '#1f2937',
    marginBottom: 12,
  },
  title: {
    color: '#9ca3af',
    fontSize: 14,
    marginBottom: 4,
  },
  value: {
    color: '#fff',
    fontSize: 16,
    fontWeight: '600',
  },
});
