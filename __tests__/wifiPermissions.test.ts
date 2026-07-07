import { PermissionsAndroid } from 'react-native';
import {
  areWifiDirectPermissionsGranted,
  getRequiredWifiDirectPermissions,
} from '../src/native/wifiPermissions';

describe('wifi direct permissions', () => {
  it('requests both location and nearby wifi permissions on Android 13+', () => {
    const permissions = getRequiredWifiDirectPermissions(33);

    expect(permissions).toEqual([
      PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION,
      PermissionsAndroid.PERMISSIONS.NEARBY_WIFI_DEVICES,
    ]);
  });

  it('accepts all required permissions as granted', () => {
    const granted = areWifiDirectPermissionsGranted(
      {
        [PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION]:
          PermissionsAndroid.RESULTS.GRANTED,
        [PermissionsAndroid.PERMISSIONS.NEARBY_WIFI_DEVICES]:
          PermissionsAndroid.RESULTS.GRANTED,
      },
      33,
    );

    expect(granted).toBe(true);
  });
});
