package com.example.fitness_club;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONObject;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MemberAdapter extends RecyclerView.Adapter<MemberAdapter.MemberViewHolder> {

    private final List<JSONObject> memberList;
    private final OnMemberClickListener listener;

    private final ExecutorService imageExecutor =
            Executors.newFixedThreadPool(3);

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface OnMemberClickListener {
        void onMemberClick(JSONObject member);
    }

    public MemberAdapter(
            List<JSONObject> memberList,
            OnMemberClickListener listener) {

        this.memberList = memberList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public MemberViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_member, parent, false);

        return new MemberViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull MemberViewHolder holder, int position) {

        JSONObject member = memberList.get(position);

        String name = member.optString("member_name", "Unknown Member");
        String phone = member.optString("phone", "No phone");
        String plan = member.optString("membership_plan", "No plan");
        String expiry = member.optString("expiry_date", "");
        String coach = member.optString("coach_name", "");

        holder.txtMemberName.setText(name);
        holder.txtMemberPhone.setText(phone);
        holder.txtMemberPlan.setText("Plan: " + plan);

        holder.txtMemberCoach.setText(
                coach.isEmpty() || coach.equals("null")
                        ? "Coach: Not assigned"
                        : "Coach: " + coach
        );

        holder.txtMemberInitial.setText(
                name.trim().isEmpty()
                        ? "?"
                        : name.trim().substring(0, 1).toUpperCase()
        );

        holder.txtMemberExpiry.setText(
                expiry.isEmpty() ? "Expiry: Not set" : "Expiry: " + expiry
        );

        boolean isExpired = false;

        if (!expiry.isEmpty()) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(
                        "yyyy-MM-dd", Locale.getDefault());

                Date expiryDate = sdf.parse(expiry);
                Date today = sdf.parse(
                        new SimpleDateFormat(
                                "yyyy-MM-dd", Locale.getDefault()
                        ).format(new Date())
                );

                if (expiryDate != null && today != null) {
                    isExpired = expiryDate.before(today);
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        holder.txtMemberStatus.setText(
                isExpired ? "Expired" : "Active"
        );

        // Reset image before loading another member's photo
        holder.imgMemberPhoto.setImageResource(R.drawable.ic_person);
        holder.imgMemberPhoto.setVisibility(View.VISIBLE);
        holder.txtMemberInitial.setVisibility(View.GONE);

        String photoUrl = member.optString("photo_url", "");

        if (photoUrl.isEmpty() || photoUrl.equals("null")) {

            holder.imgMemberPhoto.setVisibility(View.GONE);
            holder.txtMemberInitial.setVisibility(View.VISIBLE);

        } else {

            holder.imgMemberPhoto.setVisibility(View.VISIBLE);

            imageExecutor.execute(() -> {

                Bitmap bitmap = null;
                HttpURLConnection connection = null;

                try {
                    URL url = new URL(photoUrl);

                    connection = (HttpURLConnection) url.openConnection();
                    connection.setConnectTimeout(15000);
                    connection.setReadTimeout(15000);

                    connection.connect();

                    if (connection.getResponseCode() == 200) {
                        try (InputStream input =
                                     connection.getInputStream()) {

                            bitmap = BitmapFactory.decodeStream(input);
                        }
                    }

                } catch (Exception e) {
                    e.printStackTrace();

                } finally {
                    if (connection != null) {
                        connection.disconnect();
                    }
                }

                Bitmap finalBitmap = bitmap;

                mainHandler.post(() -> {

                    int currentPosition =
                            holder.getBindingAdapterPosition();

                    if (currentPosition == RecyclerView.NO_POSITION) {
                        return;
                    }

                    JSONObject currentMember =
                            memberList.get(currentPosition);

                    if (!currentMember.optString("photo_url", "")
                            .equals(photoUrl)) {
                        return;
                    }

                    if (finalBitmap != null) {
                        holder.imgMemberPhoto.setImageBitmap(finalBitmap);
                        holder.txtMemberInitial.setVisibility(View.GONE);
                    } else {
                        holder.imgMemberPhoto.setVisibility(View.GONE);
                        holder.txtMemberInitial.setVisibility(View.VISIBLE);
                    }
                });
            });
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onMemberClick(member);
            }
        });
    }

    @Override
    public int getItemCount() {
        return memberList.size();
    }

    static class MemberViewHolder extends RecyclerView.ViewHolder {

        ImageView imgMemberPhoto;

        TextView txtMemberInitial, txtMemberName, txtMemberPhone;
        TextView txtMemberStatus, txtMemberPlan;
        TextView txtMemberCoach, txtMemberExpiry;

        public MemberViewHolder(@NonNull View itemView) {
            super(itemView);

            imgMemberPhoto = itemView.findViewById(R.id.imgMemberPhoto);

            txtMemberInitial = itemView.findViewById(R.id.txtMemberInitial);
            txtMemberName = itemView.findViewById(R.id.txtMemberName);
            txtMemberPhone = itemView.findViewById(R.id.txtMemberPhone);
            txtMemberStatus = itemView.findViewById(R.id.txtMemberStatus);
            txtMemberPlan = itemView.findViewById(R.id.txtMemberPlan);
            txtMemberCoach = itemView.findViewById(R.id.txtMemberCoach);
            txtMemberExpiry = itemView.findViewById(R.id.txtMemberExpiry);
        }
    }
}