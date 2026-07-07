import { PermissionsAndroid, Platform } from 'react-native';

export function getRequiredWifiDirectPermissions(apiLevel: number) {
  if (Platform.OS !== 'android') {
    return [];
  }

  if (apiLevel >= 33) {
    return [
      PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION,
      PermissionsAndroid.PERMISSIONS.NEARBY_WIFI_DEVICES,
    ];
  }

  return [PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION];
}

export function areWifiDirectPermissionsGranted(
  results: Record<string, string>,
  apiLevel: number,
) {
  const required = getRequiredWifiDirectPermissions(apiLevel);
  return required.every(
    permission => results[permission] === PermissionsAndroid.RESULTS.GRANTED,
  );
}
