package com.pubgm.adapter;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import com.pubgm.activity.MainActivity;
import com.pubgm.R;
import com.pubgm.libhelper.ApkEnv;
import com.pubgm.libhelper.FileHelper;
import java.util.ArrayList;

public class RecyclerViewAdapter extends RecyclerView.Adapter<RecyclerViewAdapter.MyViewHolder> {
    
    public MainActivity activity;
    public ArrayList<Integer> imageValues;
    public ArrayList<String> titleValues;
    public ArrayList<String> packageValues;
    private int selectedPosition = 0; // Default select first (BGMI)
    
    public RecyclerViewAdapter(MainActivity activity, ArrayList<Integer> imageValues, ArrayList<String> titleValues, ArrayList<String> versionValues, ArrayList<String> statusValues, ArrayList<String> packageValues, ArrayList<String> genreValues, ArrayList<String> regionValues) {
        this.activity = activity;
        this.imageValues = imageValues;
        this.titleValues = titleValues;
        this.packageValues = packageValues;
        if (!packageValues.isEmpty()) {
            activity.CURRENT_PACKAGE = packageValues.get(0);
        }
    }

    @Override
    public MyViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View listItem = LayoutInflater.from(parent.getContext()).inflate(R.layout.card_games, parent, false);
        return new MyViewHolder(listItem);
    }

    @Override
    public void onBindViewHolder(MyViewHolder holder, int position) {
        holder.gameIcon.setImageResource(imageValues.get(position));
        holder.gameTitle.setText(titleValues.get(position));
        
        GradientDrawable borderDrawable = new GradientDrawable();
        borderDrawable.setCornerRadius(12);
        
        if (selectedPosition == position) {
            borderDrawable.setColor(Color.parseColor("#EBF2FF")); 
            borderDrawable.setStroke(4, Color.parseColor("#0057FF")); 
            holder.gameTitle.setTextColor(Color.parseColor("#0057FF"));
            holder.gameVersion.setTextColor(Color.parseColor("#0057FF"));
        } else {
            borderDrawable.setColor(Color.parseColor("#F5F7FA"));
            borderDrawable.setStroke(1, Color.parseColor("#E1E8F0")); 
            holder.gameTitle.setTextColor(Color.parseColor("#333333"));
            holder.gameVersion.setTextColor(Color.parseColor("#888888"));
        }
        holder.itemView.setBackground(borderDrawable);

        holder.itemView.setOnClickListener(v -> {
            int previousSelected = selectedPosition;
            selectedPosition = holder.getAdapterPosition();
            notifyItemChanged(previousSelected);
            notifyItemChanged(selectedPosition);
            activity.CURRENT_PACKAGE = packageValues.get(position);
        });
    }

    @Override
    public int getItemCount() {
        return imageValues.size();
    }

    public static class MyViewHolder extends RecyclerView.ViewHolder {
        private ImageView gameIcon;
        private TextView gameTitle;
        private TextView gameVersion;

        public MyViewHolder(View itemView) {
            super(itemView);
            gameIcon = itemView.findViewById(R.id.gameIcon);
            gameTitle = itemView.findViewById(R.id.gameTitle);
            gameVersion = itemView.findViewById(R.id.gameVersion);
        }
    }

    public void launchSelectedGame() {
        if (selectedPosition == -1) {
            activity.toast("Please select a game first");
            return;
        }
        
        String packageName = packageValues.get(selectedPosition);
        
        // Check if loader files exist
        java.io.File loaderDir = new java.io.File(activity.getFilesDir(), "loader");
        if (!loaderDir.exists() || loaderDir.listFiles() == null || loaderDir.listFiles().length == 0) {
            // Loader missing, download Saved.zip first
            com.pubgm.libhelper.DownloadZipAdapter downloader = new com.pubgm.libhelper.DownloadZipAdapter(activity);
            // Use same URL as FixCrash in ModsLoader.h - must match!
            String downloadUrl = com.pubgm.Login.safeFixCrash();
            
            downloader.startDownload(downloadUrl, new com.pubgm.libhelper.DownloadZipAdapter.DownloadCallback() {
                @Override
                public void onDownloadComplete(boolean success, String message) {
                    if (success) {
                        // After download, proceed with launch
                        activity.runOnUiThread(() -> continueLaunch(packageName));
                    } else {
                        activity.runOnUiThread(() -> activity.toast("Failed to download required files: " + message));
                    }
                }

                @Override
                public void onProgress(int progress) {
                    // Progress handled by downloader dialog
                }
            });
        } else {
            // Files exist, proceed directly
            continueLaunch(packageName);
        }
    }

    private void continueLaunch(String packageName) {
        if (ApkEnv.getInstance().isInstalled(packageName)) {
            // Inject loader into game container before launch
            ApkEnv.getInstance().tryAddLoader(packageName);
            activity.startPatcher();
            activity.launchGame(packageName);
        } else {
            FileHelper.tryInstallWithCopyObb(activity, activity.getProgresBar(), packageName);
        }
    }
}
