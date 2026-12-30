import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.List;

public class LikedConfAdapter extends BaseAdapter {

    public static class LikedConfItem {
        private String title;
        private String ping;

        public LikedConfItem(String title, String ping) {
            this.title = title;
            this.ping = ping;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getPing() {
            return ping;
        }

        public void setPing(String ping) {
            this.ping = ping;
        }
    }

    private final Context context;
    private final List<LikedConfItem> items;
    private final LayoutInflater inflater;

    public LikedConfAdapter(Context context, List<LikedConfItem> items) {
        this.context = context;
        this.items = items;
        this.inflater = LayoutInflater.from(context);
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public Object getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;

        if (convertView == null) {
            convertView = inflater.inflate(R.layout.liked_conf, parent, false);
            holder = new ViewHolder();
            holder.textTitleConfigs = convertView.findViewById(R.id.textTitleConfigs);
            holder.textPing = convertView.findViewById(R.id.textPing);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        LikedConfItem currentItem = items.get(position);
        if (currentItem != null) {
            if (holder.textTitleConfigs != null) {
                holder.textTitleConfigs.setText(currentItem.getTitle() != null ? currentItem.getTitle() : "");
            }
            if (holder.textPing != null) {
                holder.textPing.setText(currentItem.getPing() != null ? currentItem.getPing() : "");
            }
        }

        return convertView;
    }

    private static class ViewHolder {
        TextView textTitleConfigs;
        TextView textPing;
    }
}
