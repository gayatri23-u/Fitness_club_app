
package com.example.fitness_club;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MemberAdapter extends RecyclerView.Adapter<MemberAdapter.MemberViewHolder> {

    private final List<JSONObject> memberList;

    public MemberAdapter(List<JSONObject> memberList) {
        this.memberList = memberList;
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
    }

    @Override
    public int getItemCount() {
        return memberList.size();
    }

    static class MemberViewHolder extends RecyclerView.ViewHolder {

        TextView txtMemberInitial, txtMemberName, txtMemberPhone;
        TextView txtMemberStatus, txtMemberPlan;
        TextView txtMemberCoach, txtMemberExpiry;

        public MemberViewHolder(@NonNull View itemView) {
            super(itemView);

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
