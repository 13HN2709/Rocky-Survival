// Compatible minimal interface for BRouter v1.7.10 (MIT).
// Copyright (c) 2019 BRouter contributors; see assets/map_licenses/BROUTER-MIT.txt.
package btools.routingapp;
import android.os.Bundle;

interface IBRouterService {
    String getTrackFromParams(in Bundle params);
}
