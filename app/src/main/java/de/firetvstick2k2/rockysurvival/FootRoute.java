package de.firetvstick2k2.rockysurvival;

import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** Bounded, pure validation of a locally computed BRouter GeoJSON track. */
final class FootRoute {
    static final double MAX_DIRECT_METERS=25_000, MAX_ROUTE_METERS=60_000;
    static final int MAX_CHARS=250_000, MAX_POINTS=5_000;
    record Point(double lat,double lon) {
        Point {
            if(!Double.isFinite(lat)||!Double.isFinite(lon)||Math.abs(lat)>85||Math.abs(lon)>180)
                throw new IllegalArgumentException("Invalid route point");
        }
    }
    record Bounds(double south,double west,double north,double east) {
        boolean contains(Point p){return p.lat>=south&&p.lat<=north&&p.lon>=west&&p.lon<=east;}
    }
    record Track(List<Point> points,double meters){}
    static double distance(Point a,Point b){
        double lat=Math.toRadians(b.lat-a.lat),lon=Math.toRadians(b.lon-a.lon);
        double h=Math.pow(Math.sin(lat/2),2)+Math.cos(Math.toRadians(a.lat))*
                Math.cos(Math.toRadians(b.lat))*Math.pow(Math.sin(lon/2),2);
        return 12_742_000*Math.asin(Math.sqrt(Math.max(0,Math.min(1,h))));
    }
    static boolean canRoute(Point start,Point end,Bounds bounds){
        if(start==null||end==null||!bounds.contains(start)||!bounds.contains(end))return false;
        double d=distance(start,end);
        return d>=20&&d<=MAX_DIRECT_METERS;
    }
    static Track parse(String response,Point start,Point end,Bounds bounds){
        if(!canRoute(start,end,bounds)||response==null||response.length()>MAX_CHARS||!response.trim().startsWith("{"))
            throw new IllegalArgumentException("No valid route");
        try {
            JSONObject root=new JSONObject(response);
            if(!"FeatureCollection".equals(root.getString("type")))throw new IllegalArgumentException();
            JSONArray features=root.getJSONArray("features");
            if(features.length()!=1)throw new IllegalArgumentException();
            JSONObject feature=features.getJSONObject(0);
            if(!"Feature".equals(feature.getString("type")))throw new IllegalArgumentException();
            JSONObject props=feature.getJSONObject("properties");
            if(!props.getString("creator").startsWith("BRouter-"))throw new IllegalArgumentException();
            double reported=Double.parseDouble(props.getString("track-length"));
            if(!Double.isFinite(reported)||reported<=0||reported>MAX_ROUTE_METERS)throw new IllegalArgumentException();
            JSONObject geo=feature.getJSONObject("geometry");
            if(!"LineString".equals(geo.getString("type")))throw new IllegalArgumentException();
            JSONArray coords=geo.getJSONArray("coordinates");
            if(coords.length()<2||coords.length()>MAX_POINTS)throw new IllegalArgumentException();
            List<Point> points=new ArrayList<>(coords.length());
            double length=0;
            for(int i=0;i<coords.length();i++){
                JSONArray c=coords.getJSONArray(i);
                if(c.length()<2||c.length()>3||!(c.get(0) instanceof Number)||!(c.get(1) instanceof Number))
                    throw new IllegalArgumentException();
                Point point=new Point(c.getDouble(1),c.getDouble(0));
                if(!bounds.contains(point))throw new IllegalArgumentException();
                if(!points.isEmpty()){
                    double step=distance(points.get(points.size()-1),point);
                    if(step>2000)throw new IllegalArgumentException();
                    length+=step;
                }
                points.add(point);
            }
            if(distance(start,points.get(0))>100||distance(end,points.get(points.size()-1))>100||
                    length<10||length>MAX_ROUTE_METERS||Math.abs(length-reported)>Math.max(100,reported*0.15))
                throw new IllegalArgumentException();
            return new Track(java.util.Collections.unmodifiableList(points),reported);
        }catch(Exception e){throw new IllegalArgumentException("No valid route");}
    }
}
