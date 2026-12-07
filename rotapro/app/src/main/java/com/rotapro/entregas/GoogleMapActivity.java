package com.rotapro.entregas;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.widget.*;
import android.view.ViewGroup;
import com.google.android.gms.maps.*;
import com.google.android.gms.maps.model.*;
import org.json.*;
import java.util.*;

public class GoogleMapActivity extends Activity implements OnMapReadyCallback {
 private MapView mapView;
 private GoogleMap googleMap;
 private JSONObject payload;
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(Color.rgb(10,18,30));
  TextView header=new TextView(this);header.setText("Rotacam • Google Maps");header.setTextColor(Color.WHITE);header.setTextSize(20);header.setPadding(24,22,16,18);root.addView(header);
  TextView note=new TextView(this);note.setText("Mapa oficial Google • trajeto calculado pelo serviço de rotas do Rotacam");note.setTextColor(Color.LTGRAY);note.setPadding(24,0,16,14);root.addView(note);
  mapView=new MapView(this);root.addView(mapView,new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,0,1));
  Button back=new Button(this);back.setText("Voltar às entregas");back.setOnClickListener(v->finish());root.addView(back);
  setContentView(root);
  try{payload=new JSONObject(getIntent().getStringExtra("mapData"));}catch(Exception e){payload=new JSONObject();}
  mapView.onCreate(state);mapView.getMapAsync(this);
 }
 @Override public void onMapReady(GoogleMap map){
  googleMap=map;googleMap.getUiSettings().setZoomControlsEnabled(true);googleMap.getUiSettings().setCompassEnabled(true);
  LatLngBounds.Builder bounds=new LatLngBounds.Builder();int count=0;
  try{
   if(payload.has("lat")&&payload.has("lon")){LatLng me=new LatLng(payload.getDouble("lat"),payload.getDouble("lon"));map.addMarker(new MarkerOptions().position(me).title("Minha localização").icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));bounds.include(me);count++;}
   JSONArray stops=payload.optJSONArray("stops");
   if(stops!=null)for(int i=0;i<stops.length();i++){JSONObject o=stops.optJSONObject(i);if(o==null)continue;LatLng point=new LatLng(o.getDouble("lat"),o.getDouble("lon"));map.addMarker(new MarkerOptions().position(point).title(o.optString("title","Parada "+(i+1))));bounds.include(point);count++;}
   JSONArray route=payload.optJSONArray("route");
   if(route!=null&&route.length()>1){PolylineOptions line=new PolylineOptions().color(Color.rgb(0,176,140)).width(13).geodesic(false);for(int i=0;i<route.length();i++){JSONArray pt=route.getJSONArray(i);LatLng p=new LatLng(pt.getDouble(1),pt.getDouble(0));line.add(p);bounds.include(p);count++;}map.addPolyline(line);}
   if(count>0){LatLngBounds b=bounds.build();map.setOnMapLoadedCallback(()->map.animateCamera(CameraUpdateFactory.newLatLngBounds(b,75)));}
   else map.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(-23.42,-51.94),12));
  }catch(Exception e){Toast.makeText(this,"Não foi possível desenhar o trajeto: "+e.getMessage(),Toast.LENGTH_LONG).show();}
 }
 @Override protected void onStart(){super.onStart();mapView.onStart();}
 @Override protected void onResume(){super.onResume();mapView.onResume();}
 @Override protected void onPause(){mapView.onPause();super.onPause();}
 @Override protected void onStop(){mapView.onStop();super.onStop();}
 @Override protected void onDestroy(){mapView.onDestroy();super.onDestroy();}
 @Override public void onLowMemory(){super.onLowMemory();mapView.onLowMemory();}
}