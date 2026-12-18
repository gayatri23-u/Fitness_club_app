
package com.example.fitness_club;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import org.json.JSONObject;

public class CoachAdapter extends RecyclerView.Adapter<CoachAdapter.CoachViewHolder> {

    private final List<JSONObject> coachList = new ArrayList<>();

    public void setCoaches(List<JSONObject> coaches) {
        coachList.clear();
        coachList.addAll(coaches);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CoachViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_coach, parent, false);

        return new CoachViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CoachViewHolder holder, int position) {

        JSONObject coach = coachList.get(position);

        holder.txtCoachName.setText(coach.optString("coach_name", "Coach"));
        holder.txtCoachPhone.setText(coach.optString("phone", "Phone not available"));
        holder.txtCoachSpecialization.setText(
                coach.optString("specialization", "General Fitness"));

        boolean active = coach.optBoolean("is_active", false);

        holder.txtCoachStatus.setText(active ? "Active" : "Inactive");
    }

    @Override
    public int getItemCount() {
        return coachList.size();
    }

    static class CoachViewHolder extends RecyclerView.ViewHolder {

        TextView txtCoachName, txtCoachPhone;
        TextView txtCoachSpecialization, txtCoachStatus;

        CoachViewHolder(@NonNull View itemView) {
            super(itemView);

            txtCoachName = itemView.findViewById(R.id.txtCoachName);
            txtCoachPhone = itemView.findViewById(R.id.txtCoachPhone);
            txtCoachSpecialization =
                    itemView.findViewById(R.id.txtCoachSpecialization);
            txtCoachStatus = itemView.findViewById(R.id.txtCoachStatus);
        }
    }
}
